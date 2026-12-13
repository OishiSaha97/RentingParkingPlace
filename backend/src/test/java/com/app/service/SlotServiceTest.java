package com.app.service;

import com.app.dto.request.SlotCreateRequest;
import com.app.dto.request.SlotUpdateRequest;
import com.app.dto.response.SlotResponse;
import com.app.entity.LotStatus;
import com.app.entity.ParkingLot;
import com.app.entity.ParkingSlot;
import com.app.entity.SlotType;
import com.app.exception.ConflictException;
import com.app.mapper.LotMapper;
import com.app.repository.BookingRepository;
import com.app.repository.SlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlotServiceTest {

    @Mock private SlotRepository slotRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private LotService lotService;

    private SlotService slotService;

    @BeforeEach
    void setUp() {
        slotService = new SlotService(slotRepository, bookingRepository, lotService, new LotMapper());
    }

    @Test
    void deactivateSlot_withFutureBookings_throwsConflict() {
        ParkingLot lot = ParkingLot.builder().id(1L).status(LotStatus.APPROVED).build();
        ParkingSlot slot = ParkingSlot.builder().id(10L).lotId(1L).ownerId(2L).slotNumber("S-01").type(SlotType.STANDARD).active(true).build();

        when(slotRepository.findByIdAndOwnerId(10L, 2L)).thenReturn(Optional.of(slot));
        when(lotService.requireOwnedLot(2L, 1L)).thenReturn(lot);
        when(bookingRepository.existsBySlotIdAndStatusInAndEndTimeAfter(eq(10L), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> slotService.updateSlot(2L, 10L, new SlotUpdateRequest(null, false)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void deactivateSlot_noFutureBookings_succeeds() {
        ParkingLot lot = ParkingLot.builder().id(1L).status(LotStatus.APPROVED).build();
        ParkingSlot slot = ParkingSlot.builder().id(10L).lotId(1L).ownerId(2L).slotNumber("S-01").type(SlotType.STANDARD).active(true).build();

        when(slotRepository.findByIdAndOwnerId(10L, 2L)).thenReturn(Optional.of(slot));
        when(lotService.requireOwnedLot(2L, 1L)).thenReturn(lot);
        when(bookingRepository.existsBySlotIdAndStatusInAndEndTimeAfter(eq(10L), any(), any())).thenReturn(false);
        when(slotRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SlotResponse res = slotService.updateSlot(2L, 10L, new SlotUpdateRequest(SlotType.EV, false));

        assertThat(res.active()).isFalse();
        assertThat(res.type()).isEqualTo(SlotType.EV);
    }

    @Test
    void listAndAddSlot_generatesNextSlotNumber() {
        ParkingLot lot = ParkingLot.builder().id(1L).build();
        ParkingSlot s1 = ParkingSlot.builder().id(1L).lotId(1L).ownerId(2L).slotNumber("S-01").type(SlotType.STANDARD).active(true).build();
        when(lotService.requireOwnedLot(2L, 1L)).thenReturn(lot);
        when(slotRepository.findByLotIdOrderBySlotNumberAsc(1L)).thenReturn(List.of(s1));
        when(slotRepository.save(any())).thenAnswer(inv -> {
            ParkingSlot s = inv.getArgument(0);
            s.setId(2L);
            return s;
        });

        List<SlotResponse> list = slotService.listSlots(2L, 1L);
        assertThat(list).hasSize(1);

        SlotResponse added = slotService.addSlot(2L, 1L, new SlotCreateRequest(SlotType.EV));
        assertThat(added.slotNumber()).isEqualTo("S-02");
        assertThat(added.type()).isEqualTo(SlotType.EV);
    }
}
