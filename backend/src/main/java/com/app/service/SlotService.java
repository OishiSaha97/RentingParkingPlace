package com.app.service;

import com.app.dto.request.SlotCreateRequest;
import com.app.dto.request.SlotUpdateRequest;
import com.app.dto.response.SlotResponse;
import com.app.entity.BookingStatus;
import com.app.entity.LotStatus;
import com.app.entity.ParkingLot;
import com.app.entity.ParkingSlot;
import com.app.exception.ConflictException;
import com.app.exception.NotFoundException;
import com.app.mapper.LotMapper;
import com.app.repository.BookingRepository;
import com.app.repository.SlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SlotService {

    private final SlotRepository slotRepository;
    private final BookingRepository bookingRepository;
    private final LotService lotService;
    private final LotMapper lotMapper;

    @Transactional(readOnly = true)
    public List<SlotResponse> listSlots(Long ownerId, Long lotId) {
        lotService.requireOwnedLot(ownerId, lotId);
        return slotRepository.findByLotIdOrderBySlotNumberAsc(lotId).stream()
                .map(lotMapper::toSlotResponse)
                .toList();
    }

    @Transactional
    public SlotResponse addSlot(Long ownerId, Long lotId, SlotCreateRequest request) {
        ParkingLot lot = lotService.requireOwnedLot(ownerId, lotId);
        List<ParkingSlot> existing = slotRepository.findByLotIdOrderBySlotNumberAsc(lotId);

        int maxNum = 0;
        for (ParkingSlot s : existing) {
            if (s.getSlotNumber().startsWith("S-")) {
                try {
                    int n = Integer.parseInt(s.getSlotNumber().substring(2));
                    if (n > maxNum) maxNum = n;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        String nextNumber = String.format("S-%02d", maxNum + 1);

        ParkingSlot slot = ParkingSlot.builder()
                .lot(lot)
                .slotNumber(nextNumber)
                .type(request.type())
                .active(true)
                .build();

        return lotMapper.toSlotResponse(slotRepository.save(slot));
    }

    @Transactional
    public SlotResponse updateSlot(Long ownerId, Long slotId, SlotUpdateRequest request) {
        ParkingSlot slot = slotRepository.findByIdAndLotOwnerId(slotId, ownerId)
                .filter(s -> s.getLot().getStatus() != LotStatus.DELETED)
                .orElseThrow(() -> new NotFoundException("Parking slot not found"));

        if (request.type() != null) {
            slot.setType(request.type());
        }
        if (request.active() != null) {
            if (!request.active() && slot.isActive()) {
                boolean hasFutureBookings = bookingRepository.existsBySlotIdAndStatusInAndEndTimeAfter(
                        slotId,
                        List.of(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN),
                        Instant.now()
                );
                if (hasFutureBookings) {
                    throw new ConflictException("Cannot deactivate slot with future active bookings");
                }
            }
            slot.setActive(request.active());
        }

        return lotMapper.toSlotResponse(slotRepository.save(slot));
    }
}
