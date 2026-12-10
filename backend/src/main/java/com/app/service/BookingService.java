package com.app.service;

import com.app.config.AppProperties;
import com.app.dto.request.BookingRequest;
import com.app.dto.response.AvailabilityResponse;
import com.app.dto.response.BookingResponse;
import com.app.dto.response.PageResponse;
import com.app.entity.*;
import com.app.exception.BadRequestException;
import com.app.exception.ConflictException;
import com.app.exception.ForbiddenException;
import com.app.exception.NotFoundException;
import com.app.mapper.BookingMapper;
import com.app.repository.BookingRepository;
import com.app.repository.LotRepository;
import com.app.repository.SlotRepository;
import com.app.repository.UserRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {

    private static final long MIN_DURATION_MINUTES = 30;
    private static final long MAX_DURATION_MINUTES = 24 * 60;
    private static final Set<String> ALLOWED_SORTS = Set.of("startTime", "createdAt");

    private final BookingRepository bookingRepository;
    private final LotRepository lotRepository;
    private final SlotRepository slotRepository;
    private final UserRepository userRepository;
    private final BookingMapper bookingMapper;
    private final QrService qrService;
    private final AppProperties appProperties;

    @Transactional
    public BookingResponse createBooking(Long userId, BookingRequest request) {
        validateTimeWindow(request.startTime(), request.endTime());

        ParkingLot lot = lotRepository.findByIdForUpdate(request.lotId())
                .orElseThrow(() -> new NotFoundException("Parking lot not found"));

        if (lot.getStatus() != LotStatus.APPROVED) {
            throw new BadRequestException("Parking lot is not available for booking");
        }

        validateOpeningHours(lot, request.startTime(), request.endTime());

        List<ParkingSlot> freeSlots = bookingRepository.findFreeActiveSlots(
                lot.getId(), request.startTime(), request.endTime()
        );
        if (freeSlots.isEmpty()) {
            throw new ConflictException("No free slot available for the selected time range");
        }

        ParkingSlot assignedSlot = freeSlots.get(0);
        User driver = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        BigDecimal totalPrice = calculatePrice(lot.getPricePerHour(), request.startTime(), request.endTime());

        Booking booking = Booking.builder()
                .bookingCode(UUID.randomUUID().toString())
                .user(driver)
                .lot(lot)
                .slot(assignedSlot)
                .vehiclePlate(request.vehiclePlate().trim().toUpperCase())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .totalPrice(totalPrice)
                .status(BookingStatus.CONFIRMED)
                .build();

        return bookingMapper.toResponse(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailability(Long lotId, Instant startTime, Instant endTime) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new BadRequestException("End time must be after start time");
        }
        ParkingLot lot = lotRepository.findByIdAndStatus(lotId, LotStatus.APPROVED)
                .orElseThrow(() -> new NotFoundException("Parking lot not found"));

        validateOpeningHours(lot, startTime, endTime);

        int totalActive = slotRepository.countByLotIdAndActiveTrue(lot.getId());
        int freeCount = bookingRepository.findFreeActiveSlots(lot.getId(), startTime, endTime).size();
        return new AvailabilityResponse(totalActive, freeCount);
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> getMyBookings(
            Long userId,
            BookingStatus status,
            Instant from,
            Instant to,
            String sort,
            String dir,
            int page,
            int size
    ) {
        int safeSize = LotService.normalizePageSize(size);
        String sortField = (sort != null && ALLOWED_SORTS.contains(sort)) ? sort : "startTime";
        Sort.Direction direction = "asc".equalsIgnoreCase(dir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest pageable = PageRequest.of(Math.max(0, page), safeSize, Sort.by(direction, sortField));

        Specification<Booking> spec = (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("lot", JoinType.INNER);
                root.fetch("slot", JoinType.INNER);
                root.fetch("user", JoinType.INNER);
            }
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("user").get("id"), userId));
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("startTime"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Booking> bookings = bookingRepository.findAll(spec, pageable);
        return PageResponse.from(bookings.map(bookingMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public BookingResponse getMyBooking(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findByIdAndUserId(bookingId, userId)
                .orElseThrow(() -> new NotFoundException("Booking not found"));
        return bookingMapper.toResponse(booking);
    }

    @Transactional
    public BookingResponse cancelBooking(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findByIdAndUserId(bookingId, userId)
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Only confirmed bookings can be cancelled");
        }

        long cutoffMinutes = appProperties.getBooking().getCancelCutoffMinutes();
        Instant latestCancelTime = booking.getStartTime().minus(cutoffMinutes, ChronoUnit.MINUTES);
        if (Instant.now().isAfter(latestCancelTime)) {
            throw new BadRequestException("Cannot cancel within " + cutoffMinutes + " minutes of start time");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(Instant.now());
        return bookingMapper.toResponse(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public byte[] getBookingQrPng(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findByIdAndUserId(bookingId, userId)
                .orElseThrow(() -> new NotFoundException("Booking not found"));
        return qrService.generateQrPng(booking.getBookingCode(), 300, 300);
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> getOwnerBookings(
            Long ownerId,
            Long lotId,
            BookingStatus status,
            java.time.LocalDate date,
            int page,
            int size
    ) {
        int safeSize = LotService.normalizePageSize(size);
        PageRequest pageable = PageRequest.of(Math.max(0, page), safeSize, Sort.by(Sort.Direction.DESC, "startTime"));
        Instant dayStart = date != null ? date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant() : null;
        Instant dayEnd = date != null ? date.plusDays(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant() : null;

        Specification<Booking> spec = (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("lot", JoinType.INNER);
                root.fetch("slot", JoinType.INNER);
                root.fetch("user", JoinType.INNER);
            }
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("lot").get("owner").get("id"), ownerId));
            if (lotId != null) {
                predicates.add(cb.equal(root.get("lot").get("id"), lotId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (dayStart != null && dayEnd != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), dayStart));
                predicates.add(cb.lessThan(root.get("startTime"), dayEnd));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Booking> bookings = bookingRepository.findAll(spec, pageable);
        return PageResponse.from(bookings.map(bookingMapper::toResponse));
    }

    @Transactional
    public BookingResponse checkIn(Long ownerId, String bookingCode) {
        Booking booking = bookingRepository.findByBookingCode(bookingCode.trim())
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        if (!booking.getLot().getOwner().getId().equals(ownerId)) {
            throw new ForbiddenException("Booking does not belong to your parking lot");
        }

        if (booking.getStatus() == BookingStatus.CHECKED_IN) {
            throw new ConflictException("Booking is already checked in");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ConflictException("Booking cannot be checked in from status " + booking.getStatus());
        }

        Instant now = Instant.now();
        long windowMinutes = appProperties.getBooking().getCheckInWindowMinutes();
        Instant earliest = booking.getStartTime().minus(windowMinutes, ChronoUnit.MINUTES);

        if (now.isBefore(earliest)) {
            throw new BadRequestException("Too early to check in. Allowed from " + windowMinutes + " minutes before start.");
        }
        if (now.isAfter(booking.getEndTime())) {
            throw new BadRequestException("Booking has already expired");
        }

        booking.setStatus(BookingStatus.CHECKED_IN);
        booking.setCheckedInAt(now);
        return bookingMapper.toResponse(bookingRepository.save(booking));
    }

    @Transactional
    public int closeExpiredAndCompletedBookings() {
        Instant now = Instant.now();
        int expired = bookingRepository.expirePastConfirmedBookings(now);
        int completed = bookingRepository.completePastCheckedInBookings(now);
        return expired + completed;
    }

    public static BigDecimal calculatePrice(BigDecimal pricePerHour, Instant startTime, Instant endTime) {
        long minutes = Duration.between(startTime, endTime).toMinutes();
        long startedHours = (minutes + 59) / 60;
        return pricePerHour.multiply(BigDecimal.valueOf(startedHours)).setScale(2, RoundingMode.HALF_UP);
    }

    private void validateTimeWindow(Instant start, Instant end) {
        if (!end.isAfter(start)) {
            throw new BadRequestException("End time must be after start time");
        }
        if (start.isBefore(Instant.now().minusSeconds(60))) {
            throw new BadRequestException("Start time must be in the future");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < MIN_DURATION_MINUTES) {
            throw new BadRequestException("Minimum booking duration is 30 minutes");
        }
        if (minutes > MAX_DURATION_MINUTES) {
            throw new BadRequestException("Maximum booking duration is 24 hours");
        }
    }

    private void validateOpeningHours(ParkingLot lot, Instant start, Instant end) {
        if (lot.isOpen24h()) {
            return;
        }
        ZoneId zone = ZoneId.of(lot.getTimezone());
        ZonedDateTime startZoned = start.atZone(zone);
        ZonedDateTime endZoned = end.atZone(zone);

        if (!startZoned.toLocalDate().equals(endZoned.toLocalDate())) {
            throw new BadRequestException("For non-24h lots, booking must start and end on the same day");
        }
        if (startZoned.toLocalTime().isBefore(lot.getOpeningTime())
                || endZoned.toLocalTime().isAfter(lot.getClosingTime())) {
            throw new BadRequestException("Booking time is outside lot opening hours ("
                    + lot.getOpeningTime() + " - " + lot.getClosingTime() + ")");
        }
    }
}
