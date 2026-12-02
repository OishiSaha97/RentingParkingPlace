package com.app.repository;

import com.app.entity.LotStatus;
import com.app.entity.ParkingSlot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SlotRepository extends JpaRepository<ParkingSlot, Long> {
    List<ParkingSlot> findByLotIdOrderBySlotNumberAsc(Long lotId);
    int countByLotId(Long lotId);
    int countByLotIdAndActiveTrue(Long lotId);
    long countByLotOwnerIdAndLotStatusNotAndActiveTrue(Long ownerId, LotStatus excluded);
    Optional<ParkingSlot> findByIdAndLotOwnerId(Long slotId, Long ownerId);
}
