package com.app.repository;

import com.app.entity.ParkingSlot;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SlotRepository extends MongoRepository<ParkingSlot, Long> {
    List<ParkingSlot> findByLotIdOrderBySlotNumberAsc(Long lotId);
    int countByLotId(Long lotId);
    int countByLotIdAndActiveTrue(Long lotId);
    long countByLotIdInAndActiveTrue(Collection<Long> lotIds);
    Optional<ParkingSlot> findByIdAndOwnerId(Long slotId, Long ownerId);
}
