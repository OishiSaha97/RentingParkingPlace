package com.app.service;

import com.app.dto.request.LotRequest;
import com.app.dto.response.LotDetailResponse;
import com.app.dto.response.LotResponse;
import com.app.dto.response.LotSearchItemResponse;
import com.app.dto.response.PageResponse;
import com.app.entity.*;
import com.app.exception.BadRequestException;
import com.app.exception.ConflictException;
import com.app.exception.NotFoundException;
import com.app.mapper.LotMapper;
import com.app.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LotService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final Set<String> ALLOWED_SORTS = Set.of("distance", "price", "name");
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    private final LotRepository lotRepository;
    private final SlotRepository slotRepository;
    private final LotImageRepository lotImageRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final LotMapper lotMapper;

    @Transactional
    public LotResponse createLot(Long ownerId, LotRequest request) {
        if (request.totalSlots() == null || request.totalSlots() < 1) {
            throw new BadRequestException("Total slots is required and must be at least 1");
        }
        validateHoursAndTimezone(request);

        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new NotFoundException("Owner not found"));

        ParkingLot lot = ParkingLot.builder()
                .owner(owner)
                .name(request.name().trim())
                .description(request.description() != null ? request.description().trim() : null)
                .address(request.address().trim())
                .city(request.city().trim())
                .latitude(request.latitude())
                .longitude(request.longitude())
                .pricePerHour(request.pricePerHour())
                .openingTime(request.open24h() ? null : request.openingTime())
                .closingTime(request.open24h() ? null : request.closingTime())
                .open24h(request.open24h())
                .covered(request.covered())
                .evCharging(request.evCharging())
                .timezone(resolveTimezone(request.timezone()))
                .status(LotStatus.PENDING)
                .build();

        lot = lotRepository.save(lot);

        List<ParkingSlot> slots = new ArrayList<>(request.totalSlots());
        for (int i = 1; i <= request.totalSlots(); i++) {
            slots.add(ParkingSlot.builder()
                    .lot(lot)
                    .slotNumber(String.format("S-%02d", i))
                    .type(SlotType.STANDARD)
                    .active(true)
                    .build());
        }
        slotRepository.saveAll(slots);

        return lotMapper.toLotResponse(lot, slots.size(), slots.size(), List.of());
    }

    @Transactional(readOnly = true)
    public PageResponse<LotResponse> listOwnerLots(Long ownerId, LotStatus status, int page, int size) {
        int safeSize = normalizePageSize(size);
        PageRequest pageable = PageRequest.of(Math.max(0, page), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<ParkingLot> lots;
        if (status != null && status != LotStatus.DELETED) {
            lots = lotRepository.findByOwnerIdAndStatus(ownerId, status, pageable);
        } else {
            lots = lotRepository.findByOwnerIdAndStatusNot(ownerId, LotStatus.DELETED, pageable);
        }

        return PageResponse.from(lots.map(this::toLotResponseWithStats));
    }

    @Transactional(readOnly = true)
    public LotResponse getOwnerLot(Long ownerId, Long lotId) {
        ParkingLot lot = requireOwnedLot(ownerId, lotId);
        return toLotResponseWithStats(lot);
    }

    @Transactional
    public LotResponse updateLot(Long ownerId, Long lotId, LotRequest request) {
        validateHoursAndTimezone(request);
        ParkingLot lot = requireOwnedLot(ownerId, lotId);

        if (lot.getStatus() == LotStatus.APPROVED) {
            LotRequest normalized = new LotRequest(
                    request.name().trim(),
                    request.description() != null ? request.description().trim() : null,
                    request.address().trim(),
                    request.city().trim(),
                    request.latitude(),
                    request.longitude(),
                    request.pricePerHour(),
                    null,
                    request.open24h() ? null : request.openingTime(),
                    request.open24h() ? null : request.closingTime(),
                    request.open24h(),
                    request.covered(),
                    request.evCharging(),
                    resolveTimezone(request.timezone())
            );
            try {
                lot.setPendingChangesJson(JSON_MAPPER.writeValueAsString(normalized));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Failed to serialize pending lot changes", e);
            }
            lot.setHasPendingChanges(true);
            lot.setRejectReason(null);
            lot = lotRepository.save(lot);
            return toLotResponseWithStats(lot);
        }

        lot.setName(request.name().trim());
        lot.setDescription(request.description() != null ? request.description().trim() : null);
        lot.setAddress(request.address().trim());
        lot.setCity(request.city().trim());
        lot.setLatitude(request.latitude());
        lot.setLongitude(request.longitude());
        lot.setPricePerHour(request.pricePerHour());
        lot.setOpen24h(request.open24h());
        lot.setOpeningTime(request.open24h() ? null : request.openingTime());
        lot.setClosingTime(request.open24h() ? null : request.closingTime());
        lot.setCovered(request.covered());
        lot.setEvCharging(request.evCharging());
        lot.setTimezone(resolveTimezone(request.timezone()));
        if (lot.getStatus() == LotStatus.REJECTED) {
            lot.setStatus(LotStatus.PENDING);
            lot.setRejectReason(null);
        }

        lot = lotRepository.save(lot);
        return toLotResponseWithStats(lot);
    }

    @Transactional
    public void deleteLot(Long ownerId, Long lotId) {
        ParkingLot lot = requireOwnedLot(ownerId, lotId);

        boolean hasActiveFutureBookings = bookingRepository.existsByLotIdAndStatusInAndEndTimeAfter(
                lotId,
                List.of(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN),
                Instant.now()
        );
        if (hasActiveFutureBookings) {
            throw new ConflictException("Cannot delete parking lot with active or future bookings");
        }

        lot.setStatus(LotStatus.DELETED);
        lotRepository.save(lot);
    }

    @Transactional(readOnly = true)
    public PageResponse<LotSearchItemResponse> searchNearby(
            double lat,
            double lng,
            Double radiusKm,
            String q,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean covered,
            Boolean evCharging,
            Boolean open24h,
            String sort,
            String dir,
            int page,
            int size
    ) {
        double safeRadius = radiusKm == null ? 5.0 : Math.min(50.0, Math.max(0.5, radiusKm));
        int safeSize = normalizePageSize(size);
        String safeSort = (sort != null && ALLOWED_SORTS.contains(sort.toLowerCase())) ? sort.toLowerCase() : "distance";
        String safeDir = ("desc".equalsIgnoreCase(dir)) ? "desc" : "asc";
        String safeQuery = (q != null && !q.isBlank()) ? q.trim() : "";

        double latDelta = safeRadius / 111.0;
        double lngDelta = safeRadius / (111.0 * Math.max(0.1, Math.cos(Math.toRadians(lat))));

        BigDecimal safeMinPrice = minPrice != null ? minPrice : BigDecimal.ZERO;
        BigDecimal safeMaxPrice = maxPrice != null ? maxPrice : new BigDecimal("999999.99");
        int coveredFilter = covered == null ? -1 : (covered ? 1 : 0);
        int evFilter = evCharging == null ? -1 : (evCharging ? 1 : 0);
        int open24hFilter = open24h == null ? -1 : (open24h ? 1 : 0);

        Page<LotRepository.LotSearchProjection> results = lotRepository.searchNearby(
                lat,
                lng,
                lat - latDelta,
                lat + latDelta,
                lng - lngDelta,
                lng + lngDelta,
                safeRadius,
                safeQuery,
                safeMinPrice,
                safeMaxPrice,
                coveredFilter,
                evFilter,
                open24hFilter,
                Instant.now(),
                safeSort,
                safeDir,
                PageRequest.of(Math.max(0, page), safeSize)
        );

        return PageResponse.from(results.map(lotMapper::toSearchItem));
    }

    @Transactional(readOnly = true)
    public LotDetailResponse getPublicLotDetail(Long lotId) {
        ParkingLot lot = lotRepository.findByIdAndStatus(lotId, LotStatus.APPROVED)
                .orElseThrow(() -> new NotFoundException("Parking lot not found"));

        int activeSlots = slotRepository.countByLotIdAndActiveTrue(lotId);
        int occupiedNow = bookingRepository.countOccupiedActiveSlotsNow(lotId, Instant.now());
        int availableNow = Math.max(0, activeSlots - occupiedNow);
        List<LotImage> images = lotImageRepository.findByLotIdOrderByCreatedAtAsc(lotId);
        return lotMapper.toDetailResponse(lot, activeSlots, availableNow, images);
    }

    public ParkingLot requireOwnedLot(Long ownerId, Long lotId) {
        return lotRepository.findByIdAndOwnerIdAndStatusNot(lotId, ownerId, LotStatus.DELETED)
                .orElseThrow(() -> new NotFoundException("Parking lot not found"));
    }

    public LotResponse toLotResponseWithStats(ParkingLot lot) {
        int totalSlots = slotRepository.countByLotId(lot.getId());
        int activeSlots = slotRepository.countByLotIdAndActiveTrue(lot.getId());
        List<LotImage> images = lotImageRepository.findByLotIdOrderByCreatedAtAsc(lot.getId());
        return lotMapper.toLotResponse(lot, totalSlots, activeSlots, images);
    }

    private void validateHoursAndTimezone(LotRequest request) {
        if (!request.open24h()) {
            if (request.openingTime() == null || request.closingTime() == null) {
                throw new BadRequestException("Opening and closing times are required for non-24h lots");
            }
            if (!request.openingTime().isBefore(request.closingTime())) {
                throw new BadRequestException("Opening time must be before closing time");
            }
        }
        if (request.timezone() != null && !request.timezone().isBlank()) {
            try {
                ZoneId.of(request.timezone().trim());
            } catch (Exception e) {
                throw new BadRequestException("Invalid timezone: " + request.timezone());
            }
        }
    }

    private String resolveTimezone(String tz) {
        return (tz == null || tz.isBlank()) ? "Europe/Berlin" : tz.trim();
    }

    public static int normalizePageSize(int size) {
        if (size <= 0) return DEFAULT_PAGE_SIZE;
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
