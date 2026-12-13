package com.app.service;

import com.app.dto.response.OwnerDashboardResponse;
import com.app.entity.Booking;
import com.app.entity.BookingStatus;
import com.app.entity.LotStatus;
import com.app.entity.ParkingLot;
import com.app.repository.BookingRepository;
import com.app.repository.LotRepository;
import com.app.repository.SlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private LotRepository lotRepository;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(bookingRepository, slotRepository, lotRepository);
    }

    @Test
    void getOwnerDashboard_computesStatsAndOccupancy() {
        when(bookingRepository.countOwnerBookingsBetween(eq(2L), any(), any())).thenReturn(3L);
        when(bookingRepository.countByOwnerIdAndStatus(2L, BookingStatus.CHECKED_IN)).thenReturn(1L);
        when(bookingRepository.countByOwnerIdAndStatusAndStartTimeAfter(eq(2L), eq(BookingStatus.CONFIRMED), any()))
                .thenReturn(4L);
        when(bookingRepository.sumOwnerRevenue(2L)).thenReturn(new BigDecimal("48.00"));
        when(lotRepository.findByOwnerIdAndStatusNot(2L, LotStatus.DELETED))
                .thenReturn(List.of(ParkingLot.builder().id(10L).ownerId(2L).status(LotStatus.APPROVED).build()));
        when(slotRepository.countByLotIdInAndActiveTrue(List.of(10L))).thenReturn(10L);

        Instant now = Instant.now();
        Booking b = Booking.builder()
                .startTime(now.minus(168, ChronoUnit.MINUTES))
                .endTime(now)
                .build();
        when(bookingRepository.findOwnerBookingsOverlappingWindow(eq(2L), any(), any())).thenReturn(List.of(b));

        OwnerDashboardResponse res = dashboardService.getOwnerDashboard(2L);

        assertThat(res.bookingsToday()).isEqualTo(3L);
        assertThat(res.activeNow()).isEqualTo(1L);
        assertThat(res.upcoming()).isEqualTo(4L);
        assertThat(res.revenue()).isEqualByComparingTo("48.00");
        assertThat(res.occupancyLast7DaysPercent()).isGreaterThan(0.0);
    }
}
