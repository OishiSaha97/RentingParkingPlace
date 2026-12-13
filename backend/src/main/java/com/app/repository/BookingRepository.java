package com.app.repository;

import com.app.entity.Booking;
import com.app.entity.BookingStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;

public interface BookingRepository extends MongoRepository<Booking, Long>, BookingRepositoryCustom {

    boolean existsByLotIdAndStatusInAndEndTimeAfter(Long lotId, Collection<BookingStatus> statuses, Instant now);

    boolean existsBySlotIdAndStatusInAndEndTimeAfter(Long slotId, Collection<BookingStatus> statuses, Instant now);

    Optional<Booking> findByIdAndUserId(Long id, Long userId);

    Optional<Booking> findByBookingCode(String bookingCode);

    long countByOwnerIdAndStatus(Long ownerId, BookingStatus status);

    long countByOwnerIdAndStatusAndStartTimeAfter(Long ownerId, BookingStatus status, Instant now);
}
