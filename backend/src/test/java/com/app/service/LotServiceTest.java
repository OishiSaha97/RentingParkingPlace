package com.app.service;

import com.app.dto.request.LotRequest;
import com.app.dto.response.LotResponse;
import com.app.entity.*;
import com.app.exception.BadRequestException;
import com.app.exception.ConflictException;
import com.app.exception.NotFoundException;
import com.app.mapper.LotMapper;
import com.app.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LotServiceTest {

    @Mock private LotRepository lotRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private LotImageRepository lotImageRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private UserRepository userRepository;

    private LotService lotService;

    @BeforeEach
    void setUp() {
        lotService = new LotService(
                lotRepository, slotRepository, lotImageRepository, bookingRepository, userRepository, new LotMapper()
        );
    }

    @Test
    void createLot_generatesSlotsAndStartsPending() {
        User owner = User.builder().id(2L).fullName("Owner One").role(Role.OWNER).build();
        when(userRepository.findById(2L)).thenReturn(Optional.of(owner));
        when(lotRepository.save(any(ParkingLot.class))).thenAnswer(inv -> {
            ParkingLot l = inv.getArgument(0);
            l.setId(10L);
            return l;
        });
        when(slotRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        LotRequest req = new LotRequest(
                "Central Lot", "Desc", "Main St 1", "Berlin",
                new BigDecimal("52.520000"), new BigDecimal("13.405000"),
                new BigDecimal("2.50"), 5,
                LocalTime.of(8, 0), LocalTime.of(20, 0),
                false, true, false, "Europe/Berlin"
        );

        LotResponse res = lotService.createLot(2L, req);

        assertThat(res.status()).isEqualTo(LotStatus.PENDING);
        assertThat(res.totalSlots()).isEqualTo(5);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ParkingSlot>> captor = ArgumentCaptor.forClass(List.class);
        verify(slotRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).extracting(ParkingSlot::getSlotNumber)
                .containsExactly("S-01", "S-02", "S-03", "S-04", "S-05");
    }

    @Test
    void createLot_non24hWithoutHours_throwsBadRequest() {
        LotRequest req = new LotRequest(
                "Lot", null, "Addr", "Berlin",
                new BigDecimal("52.52"), new BigDecimal("13.40"),
                new BigDecimal("2.00"), 3,
                null, null, false, false, false, null
        );

        assertThatThrownBy(() -> lotService.createLot(2L, req))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getOwnerLot_notOwned_throwsNotFound() {
        when(lotRepository.findByIdAndOwnerIdAndStatusNot(10L, 99L, LotStatus.DELETED))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> lotService.getOwnerLot(99L, 10L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteLot_withFutureActiveBookings_throwsConflict() {
        ParkingLot lot = ParkingLot.builder().id(10L).status(LotStatus.APPROVED).build();
        when(lotRepository.findByIdAndOwnerIdAndStatusNot(10L, 2L, LotStatus.DELETED))
                .thenReturn(Optional.of(lot));
        when(bookingRepository.existsByLotIdAndStatusInAndEndTimeAfter(eq(10L), any(), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> lotService.deleteLot(2L, 10L))
                .isInstanceOf(ConflictException.class);
        verify(lotRepository, never()).save(any());
    }

    @Test
    void deleteLot_noActiveBookings_softDeletes() {
        ParkingLot lot = ParkingLot.builder().id(10L).status(LotStatus.APPROVED).build();
        when(lotRepository.findByIdAndOwnerIdAndStatusNot(10L, 2L, LotStatus.DELETED))
                .thenReturn(Optional.of(lot));
        when(bookingRepository.existsByLotIdAndStatusInAndEndTimeAfter(eq(10L), any(), any()))
                .thenReturn(false);

        lotService.deleteLot(2L, 10L);

        assertThat(lot.getStatus()).isEqualTo(LotStatus.DELETED);
        verify(lotRepository).save(lot);
    }

    @Test
    void listUpdateAndPublicDetail_work() {
        User owner = User.builder().id(2L).fullName("Owner").build();
        ParkingLot lot = ParkingLot.builder()
                .id(10L).owner(owner).name("Lot").address("Addr").city("Berlin")
                .latitude(new BigDecimal("52.52")).longitude(new BigDecimal("13.40"))
                .pricePerHour(new BigDecimal("2.00")).open24h(true)
                .timezone("Europe/Berlin").status(LotStatus.APPROVED).build();

        when(lotRepository.findByOwnerIdAndStatusNot(eq(2L), eq(LotStatus.DELETED), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(lot)));
        when(slotRepository.countByLotId(10L)).thenReturn(5);
        when(slotRepository.countByLotIdAndActiveTrue(10L)).thenReturn(5);
        when(lotImageRepository.findByLotIdOrderByCreatedAtAsc(10L)).thenReturn(List.of());

        assertThat(lotService.listOwnerLots(2L, null, 0, 10).content()).hasSize(1);

        when(lotRepository.findByIdAndOwnerIdAndStatusNot(10L, 2L, LotStatus.DELETED)).thenReturn(Optional.of(lot));
        when(lotRepository.save(any())).thenReturn(lot);
        LotRequest updateReq = new LotRequest(
                "Updated Lot", "New desc", "Addr 2", "Berlin",
                new BigDecimal("52.52"), new BigDecimal("13.40"),
                new BigDecimal("3.00"), null, null, null, true, true, true, "Europe/Berlin"
        );
        // Updating an APPROVED lot queues pending changes without changing live name
        LotResponse queued = lotService.updateLot(2L, 10L, updateReq);
        assertThat(queued.hasPendingChanges()).isTrue();
        assertThat(queued.name()).isEqualTo("Lot");
        assertThat(queued.pendingChanges().name()).isEqualTo("Updated Lot");

        lot.setHasPendingChanges(false);
        lot.setPendingChangesJson(null);

        when(lotRepository.findByIdAndStatus(10L, LotStatus.APPROVED)).thenReturn(Optional.of(lot));
        when(bookingRepository.countOccupiedActiveSlotsNow(eq(10L), any())).thenReturn(2);
        assertThat(lotService.getPublicLotDetail(10L).availableSlotsNow()).isEqualTo(3);

        // Updating a REJECTED lot must reset status to PENDING and clear rejectReason
        lot.setStatus(LotStatus.REJECTED);
        lot.setRejectReason("Bad photo");
        LotResponse resubmitted = lotService.updateLot(2L, 10L, updateReq);
        assertThat(resubmitted.status()).isEqualTo(LotStatus.PENDING);
        assertThat(resubmitted.name()).isEqualTo("Updated Lot");
        assertThat(resubmitted.rejectReason()).isNull();
    }
}
