package com.app.service;

import com.app.dto.response.OwnerDashboardResponse;
import com.app.entity.Booking;
import com.app.entity.BookingStatus;
import com.app.entity.LotStatus;
import com.app.entity.ParkingLot;
import com.app.repository.BookingRepository;
import com.app.repository.LotRepository;
import com.app.repository.SlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final BookingRepository bookingRepository;
    private final SlotRepository slotRepository;
    private final LotRepository lotRepository;

    public OwnerDashboardResponse getOwnerDashboard(Long ownerId) {
        Instant now = Instant.now();
        LocalDate todayUtc = LocalDate.now(ZoneOffset.UTC);
        Instant todayStart = todayUtc.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant todayEnd = todayUtc.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        long bookingsToday = bookingRepository.countOwnerBookingsBetween(ownerId, todayStart, todayEnd);
        long activeNow = bookingRepository.countByOwnerIdAndStatus(ownerId, BookingStatus.CHECKED_IN);
        long upcoming = bookingRepository.countByOwnerIdAndStatusAndStartTimeAfter(ownerId, BookingStatus.CONFIRMED, now);
        BigDecimal revenue = bookingRepository.sumOwnerRevenue(ownerId);

        double occupancyPercent = calculateLast7DaysOccupancy(ownerId, now);

        return new OwnerDashboardResponse(
                bookingsToday,
                activeNow,
                upcoming,
                revenue != null ? revenue : BigDecimal.ZERO,
                occupancyPercent
        );
    }

    private double calculateLast7DaysOccupancy(Long ownerId, Instant now) {
        List<Long> ownerLotIds = lotRepository.findByOwnerIdAndStatusNot(ownerId, LotStatus.DELETED).stream()
                .map(ParkingLot::getId)
                .toList();
        long activeSlots = ownerLotIds.isEmpty() ? 0 : slotRepository.countByLotIdInAndActiveTrue(ownerLotIds);
        if (activeSlots <= 0) {
            return 0.0;
        }
        Instant windowStart = now.minus(7, ChronoUnit.DAYS);
        List<Booking> bookings = bookingRepository.findOwnerBookingsOverlappingWindow(ownerId, windowStart, now);

        long occupiedMinutes = 0;
        for (Booking b : bookings) {
            Instant effectiveStart = b.getStartTime().isBefore(windowStart) ? windowStart : b.getStartTime();
            Instant effectiveEnd = b.getEndTime().isAfter(now) ? now : b.getEndTime();
            if (effectiveEnd.isAfter(effectiveStart)) {
                occupiedMinutes += Duration.between(effectiveStart, effectiveEnd).toMinutes();
            }
        }

        double totalCapacityMinutes = activeSlots * 7.0 * 24.0 * 60.0;
        double percent = (occupiedMinutes / totalCapacityMinutes) * 100.0;
        return Math.min(100.0, Math.round(percent * 10.0) / 10.0);
    }
}
