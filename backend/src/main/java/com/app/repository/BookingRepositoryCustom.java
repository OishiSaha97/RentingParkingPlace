package com.app.repository;

import com.app.entity.Booking;
import com.app.entity.BookingStatus;
import com.app.entity.ParkingSlot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface BookingRepositoryCustom {

    List<ParkingSlot> findFreeActiveSlots(Long lotId, Instant startTime, Instant endTime);

    int countOccupiedActiveSlotsNow(Long lotId, Instant now);

    Page<Booking> findMyBookings(Long userId, BookingStatus status, Instant fromTime, Instant toTime, Pageable pageable);

    Page<Booking> findOwnerBookings(Long ownerId, Long lotId, BookingStatus status, Instant dayStart, Instant dayEnd, Pageable pageable);

    long countOwnerBookingsBetween(Long ownerId, Instant dayStart, Instant dayEnd);

    BigDecimal sumOwnerRevenue(Long ownerId);

    List<Booking> findOwnerBookingsOverlappingWindow(Long ownerId, Instant windowStart, Instant windowEnd);

    int expirePastConfirmedBookings(Instant now);

    int completePastCheckedInBookings(Instant now);
}
