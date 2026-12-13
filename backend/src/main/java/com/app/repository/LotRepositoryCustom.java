package com.app.repository;

import com.app.entity.ParkingLot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;

public interface LotRepositoryCustom {

    Page<ParkingLot> findPendingForAdmin(Pageable pageable);

    Page<LotRepository.LotSearchProjection> searchNearby(
            double lat,
            double lng,
            double minLat,
            double maxLat,
            double minLng,
            double maxLng,
            double radiusKm,
            String q,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            int coveredFilter,
            int evFilter,
            int open24hFilter,
            Instant now,
            String sort,
            String dir,
            Pageable pageable
    );
}
