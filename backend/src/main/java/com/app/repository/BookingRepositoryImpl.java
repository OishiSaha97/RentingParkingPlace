package com.app.repository;

import com.app.entity.Booking;
import com.app.entity.BookingStatus;
import com.app.entity.ParkingSlot;
import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class BookingRepositoryImpl implements BookingRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public List<ParkingSlot> findFreeActiveSlots(Long lotId, Instant startTime, Instant endTime) {
        Query slotQuery = Query.query(Criteria.where("lotId").is(lotId).and("active").is(true))
                .with(Sort.by(Sort.Direction.ASC, "slotNumber"));
        List<ParkingSlot> activeSlots = mongoTemplate.find(slotQuery, ParkingSlot.class);
        if (activeSlots.isEmpty()) {
            return List.of();
        }

        Query overlappingQuery = Query.query(Criteria.where("lotId").is(lotId)
                .and("status").in(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN)
                .and("startTime").lt(endTime)
                .and("endTime").gt(startTime));
        Set<Long> occupiedSlotIds = mongoTemplate.find(overlappingQuery, Booking.class).stream()
                .map(Booking::getSlotId)
                .collect(Collectors.toSet());

        return activeSlots.stream()
                .filter(slot -> !occupiedSlotIds.contains(slot.getId()))
                .toList();
    }

    @Override
    public int countOccupiedActiveSlotsNow(Long lotId, Instant now) {
        List<Long> activeSlotIds = mongoTemplate.find(
                        Query.query(Criteria.where("lotId").is(lotId).and("active").is(true)),
                        ParkingSlot.class
                ).stream()
                .map(ParkingSlot::getId)
                .toList();
        if (activeSlotIds.isEmpty()) {
            return 0;
        }
        Query query = Query.query(Criteria.where("lotId").is(lotId)
                .and("slotId").in(activeSlotIds)
                .and("status").in(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN)
                .and("startTime").lte(now)
                .and("endTime").gt(now));
        return (int) mongoTemplate.find(query, Booking.class).stream()
                .map(Booking::getSlotId)
                .distinct()
                .count();
    }

    @Override
    public Page<Booking> findMyBookings(Long userId, BookingStatus status, Instant fromTime, Instant toTime, Pageable pageable) {
        List<Criteria> criteria = new ArrayList<>();
        criteria.add(Criteria.where("userId").is(userId));
        if (status != null) {
            criteria.add(Criteria.where("status").is(status));
        }
        if (fromTime != null) {
            criteria.add(Criteria.where("startTime").gte(fromTime));
        }
        if (toTime != null) {
            criteria.add(Criteria.where("startTime").lte(toTime));
        }

        Query query = Query.query(new Criteria().andOperator(criteria.toArray(new Criteria[0])));
        long total = mongoTemplate.count(query, Booking.class);
        query.with(pageable);
        List<Booking> content = mongoTemplate.find(query, Booking.class);
        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public Page<Booking> findOwnerBookings(Long ownerId, Long lotId, BookingStatus status, Instant dayStart, Instant dayEnd, Pageable pageable) {
        List<Criteria> criteria = new ArrayList<>();
        criteria.add(Criteria.where("ownerId").is(ownerId));
        if (lotId != null) {
            criteria.add(Criteria.where("lotId").is(lotId));
        }
        if (status != null) {
            criteria.add(Criteria.where("status").is(status));
        }
        if (dayStart != null && dayEnd != null) {
            criteria.add(Criteria.where("startTime").gte(dayStart).lt(dayEnd));
        }

        Query query = Query.query(new Criteria().andOperator(criteria.toArray(new Criteria[0])));
        long total = mongoTemplate.count(query, Booking.class);
        query.with(pageable);
        List<Booking> content = mongoTemplate.find(query, Booking.class);
        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public long countOwnerBookingsBetween(Long ownerId, Instant dayStart, Instant dayEnd) {
        Query query = Query.query(Criteria.where("ownerId").is(ownerId)
                .and("startTime").gte(dayStart).lt(dayEnd)
                .and("status").ne(BookingStatus.CANCELLED));
        return mongoTemplate.count(query, Booking.class);
    }

    @Override
    public BigDecimal sumOwnerRevenue(Long ownerId) {
        Query query = Query.query(Criteria.where("ownerId").is(ownerId)
                .and("status").in(BookingStatus.CHECKED_IN, BookingStatus.COMPLETED));
        return mongoTemplate.find(query, Booking.class).stream()
                .map(Booking::getTotalPrice)
                .filter(p -> p != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public List<Booking> findOwnerBookingsOverlappingWindow(Long ownerId, Instant windowStart, Instant windowEnd) {
        Query query = Query.query(Criteria.where("ownerId").is(ownerId)
                .and("status").in(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN, BookingStatus.COMPLETED)
                .and("endTime").gt(windowStart)
                .and("startTime").lt(windowEnd));
        return mongoTemplate.find(query, Booking.class);
    }

    @Override
    public int expirePastConfirmedBookings(Instant now) {
        Query query = Query.query(Criteria.where("status").is(BookingStatus.CONFIRMED).and("endTime").lt(now));
        UpdateResult result = mongoTemplate.updateMulti(query, Update.update("status", BookingStatus.EXPIRED), Booking.class);
        return (int) result.getModifiedCount();
    }

    @Override
    public int completePastCheckedInBookings(Instant now) {
        Query query = Query.query(Criteria.where("status").is(BookingStatus.CHECKED_IN).and("endTime").lt(now));
        UpdateResult result = mongoTemplate.updateMulti(query, Update.update("status", BookingStatus.COMPLETED), Booking.class);
        return (int) result.getModifiedCount();
    }
}
