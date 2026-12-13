package com.app.repository;

import com.app.entity.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

@RequiredArgsConstructor
public class LotRepositoryImpl implements LotRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<ParkingLot> findPendingForAdmin(Pageable pageable) {
        Criteria criteria = new Criteria().orOperator(
                Criteria.where("status").is(LotStatus.PENDING),
                new Criteria().andOperator(
                        Criteria.where("status").is(LotStatus.APPROVED),
                        Criteria.where("hasPendingChanges").is(true)
                )
        );
        Query query = Query.query(criteria);
        long total = mongoTemplate.count(query, ParkingLot.class);
        query.with(pageable);
        List<ParkingLot> content = mongoTemplate.find(query, ParkingLot.class);
        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public Page<LotRepository.LotSearchProjection> searchNearby(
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
    ) {
        List<Criteria> criteria = new ArrayList<>();
        criteria.add(Criteria.where("status").is(LotStatus.APPROVED));

        if (coveredFilter != -1) {
            criteria.add(Criteria.where("covered").is(coveredFilter == 1));
        }
        if (evFilter != -1) {
            criteria.add(Criteria.where("evCharging").is(evFilter == 1));
        }
        if (open24hFilter != -1) {
            criteria.add(Criteria.where("open24h").is(open24hFilter == 1));
        }
        if (q != null && !q.isBlank()) {
            String escaped = Pattern.quote(q.trim());
            criteria.add(new Criteria().orOperator(
                    Criteria.where("name").regex(escaped, "i"),
                    Criteria.where("city").regex(escaped, "i")
            ));
        }

        Query query = Query.query(new Criteria().andOperator(criteria.toArray(new Criteria[0])));
        List<ParkingLot> candidates = mongoTemplate.find(query, ParkingLot.class);

        List<LotSearchResult> matched = new ArrayList<>();
        for (ParkingLot lot : candidates) {
            if (lot.getLatitude() == null || lot.getLongitude() == null || lot.getPricePerHour() == null) {
                continue;
            }
            double lotLat = lot.getLatitude().doubleValue();
            double lotLng = lot.getLongitude().doubleValue();
            if (lotLat < minLat || lotLat > maxLat || lotLng < minLng || lotLng > maxLng) {
                continue;
            }
            if (lot.getPricePerHour().compareTo(minPrice) < 0 || lot.getPricePerHour().compareTo(maxPrice) > 0) {
                continue;
            }
            double distanceKm = haversineKm(lat, lng, lotLat, lotLng);
            if (distanceKm > radiusKm) {
                continue;
            }

            int totalSlots = (int) mongoTemplate.count(
                    Query.query(Criteria.where("lotId").is(lot.getId()).and("active").is(true)),
                    ParkingSlot.class
            );
            int occupiedNow = countOccupiedActiveSlotsNow(lot.getId(), now);
            int availableNow = Math.max(0, totalSlots - occupiedNow);

            Query imageQuery = Query.query(Criteria.where("lotId").is(lot.getId()))
                    .with(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "createdAt"))
                    .limit(1);
            LotImage mainImage = mongoTemplate.findOne(imageQuery, LotImage.class);

            matched.add(new LotSearchResult(
                    lot.getId(),
                    lot.getName(),
                    lot.getAddress(),
                    lot.getCity(),
                    lot.getLatitude(),
                    lot.getLongitude(),
                    lot.getPricePerHour(),
                    lot.isCovered(),
                    lot.isEvCharging(),
                    lot.isOpen24h(),
                    distanceKm,
                    totalSlots,
                    availableNow,
                    mainImage != null ? mainImage.getFileName() : null
            ));
        }

        Comparator<LotSearchResult> comparator = switch (sort) {
            case "price" -> Comparator.comparing(LotSearchResult::getPricePerHour);
            case "name" -> Comparator.comparing(LotSearchResult::getName, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparing(LotSearchResult::getDistanceKm);
        };
        if ("desc".equalsIgnoreCase(dir)) {
            comparator = comparator.reversed();
        }
        comparator = comparator.thenComparing(LotSearchResult::getId);
        matched.sort(comparator);

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), matched.size());
        List<LotRepository.LotSearchProjection> pageContent = start >= matched.size()
                ? List.of()
                : new ArrayList<>(matched.subList(start, end));

        return new PageImpl<>(pageContent, pageable, matched.size());
    }

    private int countOccupiedActiveSlotsNow(Long lotId, Instant now) {
        List<Long> activeSlotIds = mongoTemplate.find(
                        Query.query(Criteria.where("lotId").is(lotId).and("active").is(true)),
                        ParkingSlot.class
                ).stream()
                .map(ParkingSlot::getId)
                .toList();
        if (activeSlotIds.isEmpty()) {
            return 0;
        }
        Query bookingQuery = Query.query(Criteria.where("lotId").is(lotId)
                .and("slotId").in(activeSlotIds)
                .and("status").in(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN)
                .and("startTime").lte(now)
                .and("endTime").gt(now));
        return (int) mongoTemplate.find(bookingQuery, Booking.class).stream()
                .map(Booking::getSlotId)
                .distinct()
                .count();
    }

    private static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return 6371.0 * c;
    }

    private record LotSearchResult(
            Long id,
            String name,
            String address,
            String city,
            BigDecimal latitude,
            BigDecimal longitude,
            BigDecimal pricePerHour,
            Boolean covered,
            Boolean evCharging,
            Boolean open24h,
            Double distanceKm,
            Integer totalSlots,
            Integer availableSlotsNow,
            String mainImageFileName
    ) implements LotRepository.LotSearchProjection {
        @Override public Long getId() { return id; }
        @Override public String getName() { return name; }
        @Override public String getAddress() { return address; }
        @Override public String getCity() { return city; }
        @Override public BigDecimal getLatitude() { return latitude; }
        @Override public BigDecimal getLongitude() { return longitude; }
        @Override public BigDecimal getPricePerHour() { return pricePerHour; }
        @Override public Boolean getCovered() { return covered; }
        @Override public Boolean getEvCharging() { return evCharging; }
        @Override public Boolean getOpen24h() { return open24h; }
        @Override public Double getDistanceKm() { return distanceKm; }
        @Override public Integer getTotalSlots() { return totalSlots; }
        @Override public Integer getAvailableSlotsNow() { return availableSlotsNow; }
        @Override public String getMainImageFileName() { return mainImageFileName; }
    }
}
