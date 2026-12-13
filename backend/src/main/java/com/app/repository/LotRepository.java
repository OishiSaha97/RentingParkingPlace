package com.app.repository;

import com.app.entity.LotStatus;
import com.app.entity.ParkingLot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface LotRepository extends MongoRepository<ParkingLot, Long>, LotRepositoryCustom {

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

    List<ParkingLot> findByOwnerIdAndStatusNot(Long ownerId, LotStatus excluded);

    Page<ParkingLot> findByOwnerIdAndStatus(Long ownerId, LotStatus status, Pageable pageable);

    Optional<ParkingLot> findByIdAndOwnerIdAndStatusNot(Long id, Long ownerId, LotStatus excluded);

    Page<ParkingLot> findByStatus(LotStatus status, Pageable pageable);

    Optional<ParkingLot> findByIdAndStatus(Long id, LotStatus status);

    boolean existsByNameAndOwnerId(String name, Long ownerId);
}
