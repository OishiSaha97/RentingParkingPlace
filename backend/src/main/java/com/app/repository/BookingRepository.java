package com.app.repository;

import com.app.entity.Booking;
import com.app.entity.BookingStatus;
import com.app.entity.ParkingSlot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    boolean existsByLotIdAndStatusInAndEndTimeAfter(Long lotId, Collection<BookingStatus> statuses, Instant now);

    boolean existsBySlotIdAndStatusInAndEndTimeAfter(Long slotId, Collection<BookingStatus> statuses, Instant now);

    Optional<Booking> findByIdAndUserId(Long id, Long userId);

    Optional<Booking> findByBookingCode(String bookingCode);

    @Query("""
            SELECT s FROM ParkingSlot s
            WHERE s.lot.id = :lotId
              AND s.active = true
              AND NOT EXISTS (
                  SELECT 1 FROM Booking b
                  WHERE b.slot.id = s.id
                    AND b.status IN ('CONFIRMED', 'CHECKED_IN')
                    AND b.startTime < :endTime
                    AND b.endTime > :startTime
              )
            ORDER BY s.slotNumber ASC
            """)
    List<ParkingSlot> findFreeActiveSlots(
            @Param("lotId") Long lotId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    @Query("""
            SELECT COUNT(DISTINCT b.slot.id) FROM Booking b
            WHERE b.lot.id = :lotId
              AND b.slot.active = true
              AND b.status IN ('CONFIRMED', 'CHECKED_IN')
              AND b.startTime <= :now
              AND b.endTime > :now
            """)
    int countOccupiedActiveSlotsNow(@Param("lotId") Long lotId, @Param("now") Instant now);

    @Query(value = """
            SELECT b FROM Booking b
            JOIN FETCH b.lot l
            JOIN FETCH b.slot s
            JOIN FETCH b.user u
            WHERE b.user.id = :userId
              AND (:status IS NULL OR b.status = :status)
              AND (:fromTime IS NULL OR b.startTime >= :fromTime)
              AND (:toTime IS NULL OR b.startTime <= :toTime)
            """,
            countQuery = """
            SELECT COUNT(b) FROM Booking b
            WHERE b.user.id = :userId
              AND (:status IS NULL OR b.status = :status)
              AND (:fromTime IS NULL OR b.startTime >= :fromTime)
              AND (:toTime IS NULL OR b.startTime <= :toTime)
            """)
    Page<Booking> findMyBookings(
            @Param("userId") Long userId,
            @Param("status") BookingStatus status,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            Pageable pageable
    );

    @Query(value = """
            SELECT b FROM Booking b
            JOIN FETCH b.lot l
            JOIN FETCH b.slot s
            JOIN FETCH b.user u
            WHERE l.owner.id = :ownerId
              AND (:lotId IS NULL OR l.id = :lotId)
              AND (:status IS NULL OR b.status = :status)
              AND (:dayStart IS NULL OR (b.startTime >= :dayStart AND b.startTime < :dayEnd))
            """,
            countQuery = """
            SELECT COUNT(b) FROM Booking b
            WHERE b.lot.owner.id = :ownerId
              AND (:lotId IS NULL OR b.lot.id = :lotId)
              AND (:status IS NULL OR b.status = :status)
              AND (:dayStart IS NULL OR (b.startTime >= :dayStart AND b.startTime < :dayEnd))
            """)
    Page<Booking> findOwnerBookings(
            @Param("ownerId") Long ownerId,
            @Param("lotId") Long lotId,
            @Param("status") BookingStatus status,
            @Param("dayStart") Instant dayStart,
            @Param("dayEnd") Instant dayEnd,
            Pageable pageable
    );

    @Query("""
            SELECT COUNT(b) FROM Booking b
            WHERE b.lot.owner.id = :ownerId
              AND b.startTime >= :dayStart
              AND b.startTime < :dayEnd
              AND b.status <> 'CANCELLED'
            """)
    long countOwnerBookingsBetween(
            @Param("ownerId") Long ownerId,
            @Param("dayStart") Instant dayStart,
            @Param("dayEnd") Instant dayEnd
    );

    long countByLotOwnerIdAndStatus(Long ownerId, BookingStatus status);

    long countByLotOwnerIdAndStatusAndStartTimeAfter(Long ownerId, BookingStatus status, Instant now);

    @Query("""
            SELECT COALESCE(SUM(b.totalPrice), 0) FROM Booking b
            WHERE b.lot.owner.id = :ownerId
              AND b.status IN ('CHECKED_IN', 'COMPLETED')
            """)
    BigDecimal sumOwnerRevenue(@Param("ownerId") Long ownerId);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.lot.owner.id = :ownerId
              AND b.status IN ('CONFIRMED', 'CHECKED_IN', 'COMPLETED')
              AND b.endTime > :windowStart
              AND b.startTime < :windowEnd
            """)
    List<Booking> findOwnerBookingsOverlappingWindow(
            @Param("ownerId") Long ownerId,
            @Param("windowStart") Instant windowStart,
            @Param("windowEnd") Instant windowEnd
    );

    @Modifying
    @Query("UPDATE Booking b SET b.status = 'EXPIRED' WHERE b.status = 'CONFIRMED' AND b.endTime < :now")
    int expirePastConfirmedBookings(@Param("now") Instant now);

    @Modifying
    @Query("UPDATE Booking b SET b.status = 'COMPLETED' WHERE b.status = 'CHECKED_IN' AND b.endTime < :now")
    int completePastCheckedInBookings(@Param("now") Instant now);
}
