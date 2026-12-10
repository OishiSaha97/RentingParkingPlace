package com.app.service;

import com.app.config.AppProperties;
import com.app.dto.request.BookingRequest;
import com.app.dto.response.BookingResponse;
import com.app.entity.*;
import com.app.exception.BadRequestException;
import com.app.exception.ConflictException;
import com.app.exception.NotFoundException;
import com.app.mapper.BookingMapper;
import com.app.repository.BookingRepository;
import com.app.repository.LotRepository;
import com.app.repository.SlotRepository;
import com.app.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private LotRepository lotRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private UserRepository userRepository;

    private BookingService bookingService;
    private QrService qrService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getBooking().setCancelCutoffMinutes(30);
        qrService = new QrService();
        bookingService = new BookingService(
                bookingRepository, lotRepository, slotRepository, userRepository,
                new BookingMapper(), qrService, props
        );
    }

    @Test
    void calculatePrice_exactAndPartialHours() {
        Instant start = Instant.parse("2026-12-02T10:00:00Z");
        assertThat(BookingService.calculatePrice(new BigDecimal("2.00"), start, start.plus(2, ChronoUnit.HOURS)))
                .isEqualByComparingTo("4.00");
        assertThat(BookingService.calculatePrice(new BigDecimal("2.00"), start, start.plus(135, ChronoUnit.MINUTES)))
                .isEqualByComparingTo("6.00");
    }

    @Test
    void createBooking_pastStartOrBadDuration_throwsBadRequest() {
        Instant now = Instant.now();
        assertThatThrownBy(() -> bookingService.createBooking(1L,
                new BookingRequest(1L, now.minus(10, ChronoUnit.MINUTES), now.plus(1, ChronoUnit.HOURS), "B-123")))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> bookingService.createBooking(1L,
                new BookingRequest(1L, now.plus(1, ChronoUnit.HOURS), now.plus(70, ChronoUnit.MINUTES), "B-123")))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> bookingService.createBooking(1L,
                new BookingRequest(1L, now.plus(1, ChronoUnit.HOURS), now.plus(26, ChronoUnit.HOURS), "B-123")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void createBooking_outsideOpeningHours_throwsBadRequest() {
        ParkingLot lot = ParkingLot.builder()
                .id(1L).status(LotStatus.APPROVED).open24h(false)
                .openingTime(LocalTime.of(8, 0)).closingTime(LocalTime.of(20, 0))
                .timezone("Europe/Berlin").pricePerHour(new BigDecimal("2.00")).build();
        when(lotRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(lot));

        ZoneId berlin = ZoneId.of("Europe/Berlin");
        LocalDate tomorrow = LocalDate.now(berlin).plusDays(1);
        Instant start = tomorrow.atTime(19, 0).atZone(berlin).toInstant();
        Instant end = tomorrow.atTime(21, 0).atZone(berlin).toInstant();

        assertThatThrownBy(() -> bookingService.createBooking(1L, new BookingRequest(1L, start, end, "B-123")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void createBooking_noFreeSlot_throwsConflict() {
        ParkingLot lot = ParkingLot.builder()
                .id(1L).status(LotStatus.APPROVED).open24h(true)
                .timezone("Europe/Berlin").pricePerHour(new BigDecimal("2.00")).build();
        when(lotRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(lot));
        when(bookingRepository.findFreeActiveSlots(eq(1L), any(), any())).thenReturn(List.of());

        Instant start = Instant.now().plus(2, ChronoUnit.HOURS);
        Instant end = start.plus(2, ChronoUnit.HOURS);

        assertThatThrownBy(() -> bookingService.createBooking(1L, new BookingRequest(1L, start, end, "B-123")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void createBooking_valid_assignsSlotAndComputesPrice() {
        User driver = User.builder().id(5L).fullName("Driver").email("d@parking.test").role(Role.DRIVER).build();
        ParkingLot lot = ParkingLot.builder()
                .id(1L).name("City Lot").address("Addr").city("Berlin")
                .latitude(new BigDecimal("52.52")).longitude(new BigDecimal("13.40"))
                .status(LotStatus.APPROVED).open24h(true)
                .timezone("Europe/Berlin").pricePerHour(new BigDecimal("2.00")).build();
        ParkingSlot slot = ParkingSlot.builder().id(10L).lot(lot).slotNumber("S-01").active(true).build();

        when(lotRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(lot));
        when(bookingRepository.findFreeActiveSlots(eq(1L), any(), any())).thenReturn(List.of(slot));
        when(userRepository.findById(5L)).thenReturn(Optional.of(driver));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(99L);
            return b;
        });

        Instant start = Instant.now().plus(2, ChronoUnit.HOURS);
        Instant end = start.plus(135, ChronoUnit.MINUTES);

        BookingResponse res = bookingService.createBooking(5L, new BookingRequest(1L, start, end, "ab-123"));

        assertThat(res.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(res.slotNumber()).isEqualTo("S-01");
        assertThat(res.vehiclePlate()).isEqualTo("AB-123");
        assertThat(res.totalPrice()).isEqualByComparingTo("6.00");
        assertThat(res.bookingCode()).isNotBlank();
    }

    @Test
    void cancelBooking_withinCutoff_throwsBadRequest() {
        Booking booking = Booking.builder()
                .id(1L).status(BookingStatus.CONFIRMED)
                .startTime(Instant.now().plus(15, ChronoUnit.MINUTES)).build();
        when(bookingRepository.findByIdAndUserId(1L, 5L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(5L, 1L))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void cancelBooking_beforeCutoff_cancels() {
        ParkingLot lot = ParkingLot.builder().id(1L).name("L").address("A").city("B")
                .latitude(BigDecimal.ONE).longitude(BigDecimal.ONE).build();
        ParkingSlot slot = ParkingSlot.builder().id(1L).slotNumber("S-01").build();
        User driver = User.builder().id(5L).fullName("D").email("d@t").build();
        Booking booking = Booking.builder()
                .id(1L).bookingCode("code-1").lot(lot).slot(slot).user(driver)
                .vehiclePlate("B-1").totalPrice(BigDecimal.TEN)
                .status(BookingStatus.CONFIRMED)
                .startTime(Instant.now().plus(2, ChronoUnit.HOURS))
                .endTime(Instant.now().plus(4, ChronoUnit.HOURS)).build();

        when(bookingRepository.findByIdAndUserId(1L, 5L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse res = bookingService.cancelBooking(5L, 1L);

        assertThat(res.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(res.cancelledAt()).isNotNull();
    }

    @Test
    void getMyBooking_notOwner_throwsNotFound() {
        when(bookingRepository.findByIdAndUserId(1L, 99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookingService.getMyBooking(99L, 1L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getBookingQrPng_returnsPngBytes() {
        Booking booking = Booking.builder().id(1L).bookingCode("123e4567-e89b-12d3-a456-426614174000").build();
        when(bookingRepository.findByIdAndUserId(1L, 5L)).thenReturn(Optional.of(booking));

        byte[] png = bookingService.getBookingQrPng(5L, 1L);
        assertThat(png).hasSizeGreaterThan(100);
        // PNG magic header
        assertThat(png[0]).isEqualTo((byte) 0x89);
        assertThat(png[1]).isEqualTo((byte) 0x50);
    }

    @Test
    void getAvailability_returnsCounts() {
        ParkingLot lot = ParkingLot.builder().id(1L).status(LotStatus.APPROVED).open24h(true).build();
        when(lotRepository.findByIdAndStatus(1L, LotStatus.APPROVED)).thenReturn(Optional.of(lot));
        when(slotRepository.countByLotIdAndActiveTrue(1L)).thenReturn(5);
        when(bookingRepository.findFreeActiveSlots(eq(1L), any(), any()))
                .thenReturn(List.of(ParkingSlot.builder().id(1L).build(), ParkingSlot.builder().id(2L).build()));

        Instant start = Instant.now().plus(1, ChronoUnit.HOURS);
        var avail = bookingService.getAvailability(1L, start, start.plus(2, ChronoUnit.HOURS));
        assertThat(avail.totalSlots()).isEqualTo(5);
        assertThat(avail.freeSlots()).isEqualTo(2);
    }

    @Test
    void getAvailability_outsideOpeningHours_throwsBadRequest() {
        ParkingLot lot = ParkingLot.builder()
                .id(1L)
                .status(LotStatus.APPROVED)
                .open24h(false)
                .openingTime(LocalTime.of(10, 0))
                .closingTime(LocalTime.of(23, 0))
                .timezone("Europe/Berlin")
                .build();
        when(lotRepository.findByIdAndStatus(1L, LotStatus.APPROVED)).thenReturn(Optional.of(lot));

        Instant start = ZonedDateTime.of(LocalDate.now().plusDays(1), LocalTime.of(23, 15), ZoneId.of("Europe/Berlin")).toInstant();
        Instant end = start.plus(30, ChronoUnit.MINUTES);

        assertThatThrownBy(() -> bookingService.getAvailability(1L, start, end))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("outside lot opening hours");
    }
}
