package com.app.repository;

import com.app.entity.LotStatus;
import com.app.entity.ParkingLot;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public interface LotRepository extends JpaRepository<ParkingLot, Long> {

    interface LotSearchProjection {
        Long getId();
        String getName();
        String getAddress();
        String getCity();
        BigDecimal getLatitude();
        BigDecimal getLongitude();
        BigDecimal getPricePerHour();
        Boolean getCovered();
        Boolean getEvCharging();
        Boolean getOpen24h();
        Double getDistanceKm();
        Integer getTotalSlots();
        Integer getAvailableSlotsNow();
        String getMainImageFileName();
    }

    Page<ParkingLot> findByOwnerIdAndStatusNot(Long ownerId, LotStatus excluded, Pageable pageable);

    Page<ParkingLot> findByOwnerIdAndStatus(Long ownerId, LotStatus status, Pageable pageable);

    Optional<ParkingLot> findByIdAndOwnerIdAndStatusNot(Long id, Long ownerId, LotStatus excluded);

    Page<ParkingLot> findByStatus(LotStatus status, Pageable pageable);

    @Query("SELECT l FROM ParkingLot l WHERE l.status = 'PENDING' OR (l.status = 'APPROVED' AND l.hasPendingChanges = true)")
    Page<ParkingLot> findPendingForAdmin(Pageable pageable);

    Optional<ParkingLot> findByIdAndStatus(Long id, LotStatus status);

    boolean existsByNameAndOwnerId(String name, Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM ParkingLot l WHERE l.id = :id")
    Optional<ParkingLot> findByIdForUpdate(@Param("id") Long id);

    @Query(value = """
            SELECT * FROM (
                SELECT
                    p.id AS id,
                    p.name AS name,
                    p.address AS address,
                    p.city AS city,
                    p.latitude AS latitude,
                    p.longitude AS longitude,
                    p.price_per_hour AS pricePerHour,
                    p.is_covered AS covered,
                    p.has_ev_charging AS evCharging,
                    p.is_24h AS open24h,
                    (6371.0 * ACOS(
                        LEAST(1.0, GREATEST(-1.0,
                            COS(RADIANS(:lat)) * COS(RADIANS(p.latitude)) *
                            COS(RADIANS(p.longitude) - RADIANS(:lng)) +
                            SIN(RADIANS(:lat)) * SIN(RADIANS(p.latitude))
                        ))
                    )) AS distanceKm,
                    (SELECT COUNT(*) FROM parking_slots ps WHERE ps.lot_id = p.id AND ps.active = TRUE) AS totalSlots,
                    (SELECT COUNT(*) FROM parking_slots ps
                        WHERE ps.lot_id = p.id AND ps.active = TRUE
                        AND NOT EXISTS (
                            SELECT 1 FROM bookings b
                            WHERE b.slot_id = ps.id
                              AND b.status IN ('CONFIRMED', 'CHECKED_IN')
                              AND b.start_time <= :now
                              AND b.end_time > :now
                        )
                    ) AS availableSlotsNow,
                    (SELECT li.file_name FROM lot_images li WHERE li.lot_id = p.id ORDER BY li.created_at ASC LIMIT 1) AS mainImageFileName
                FROM parking_lots p
                WHERE p.status = 'APPROVED'
                  AND p.latitude BETWEEN :minLat AND :maxLat
                  AND p.longitude BETWEEN :minLng AND :maxLng
                  AND (:q = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(p.city) LIKE LOWER(CONCAT('%', :q, '%')))
                  AND p.price_per_hour >= :minPrice
                  AND p.price_per_hour <= :maxPrice
                  AND (:coveredFilter = -1 OR p.is_covered = (:coveredFilter = 1))
                  AND (:evFilter = -1 OR p.has_ev_charging = (:evFilter = 1))
                  AND (:open24hFilter = -1 OR p.is_24h = (:open24hFilter = 1))
            ) sub
            WHERE sub.distanceKm <= :radiusKm
            ORDER BY
                CASE WHEN :sort = 'distance' AND :dir = 'asc' THEN sub.distanceKm END ASC,
                CASE WHEN :sort = 'distance' AND :dir = 'desc' THEN sub.distanceKm END DESC,
                CASE WHEN :sort = 'price' AND :dir = 'asc' THEN sub.pricePerHour END ASC,
                CASE WHEN :sort = 'price' AND :dir = 'desc' THEN sub.pricePerHour END DESC,
                CASE WHEN :sort = 'name' AND :dir = 'asc' THEN sub.name END ASC,
                CASE WHEN :sort = 'name' AND :dir = 'desc' THEN sub.name END DESC,
                sub.id ASC
            """,
            countQuery = """
            SELECT COUNT(*) FROM (
                SELECT
                    p.id,
                    (6371.0 * ACOS(
                        LEAST(1.0, GREATEST(-1.0,
                            COS(RADIANS(:lat)) * COS(RADIANS(p.latitude)) *
                            COS(RADIANS(p.longitude) - RADIANS(:lng)) +
                            SIN(RADIANS(:lat)) * SIN(RADIANS(p.latitude))
                        ))
                    )) AS distanceKm
                FROM parking_lots p
                WHERE p.status = 'APPROVED'
                  AND p.latitude BETWEEN :minLat AND :maxLat
                  AND p.longitude BETWEEN :minLng AND :maxLng
                  AND (:q = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(p.city) LIKE LOWER(CONCAT('%', :q, '%')))
                  AND p.price_per_hour >= :minPrice
                  AND p.price_per_hour <= :maxPrice
                  AND (:coveredFilter = -1 OR p.is_covered = (:coveredFilter = 1))
                  AND (:evFilter = -1 OR p.has_ev_charging = (:evFilter = 1))
                  AND (:open24hFilter = -1 OR p.is_24h = (:open24hFilter = 1))
            ) sub
            WHERE sub.distanceKm <= :radiusKm
            """,
            nativeQuery = true)
    Page<LotSearchProjection> searchNearby(
            @Param("lat") double lat,
            @Param("lng") double lng,
            @Param("minLat") double minLat,
            @Param("maxLat") double maxLat,
            @Param("minLng") double minLng,
            @Param("maxLng") double maxLng,
            @Param("radiusKm") double radiusKm,
            @Param("q") String q,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("coveredFilter") int coveredFilter,
            @Param("evFilter") int evFilter,
            @Param("open24hFilter") int open24hFilter,
            @Param("now") Instant now,
            @Param("sort") String sort,
            @Param("dir") String dir,
            Pageable pageable
    );
}
