package com.app.service;

import com.app.config.AppProperties;
import com.app.dto.response.BookingResponse;
import com.app.entity.*;
import com.app.exception.BadRequestException;
import com.app.exception.ConflictException;
import com.app.exception.ForbiddenException;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceStep4Test {

    @Mock private BookingRepository bookingRepository;
    @Mock private LotRepository lotRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private UserRepository userRepository;

    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getBooking().setCheckInWindowMinutes(15);
        bookingService = new BookingService(
                bookingRepository, lotRepository, slotRepository, userRepository,
                new BookingMapper(), new QrService(), props
        );
    }

    private Booking sampleBooking(Long ownerId, BookingStatus status, Instant start, Instant end) {
        User owner = User.builder().id(ownerId).build();
        User driver = User.builder().id(10L).fullName("Driver").email("d@parking.test").build();
        ParkingLot lot = ParkingLot.builder().id(1L).owner(owner).name("Lot").address("Addr").city("Berlin")
                .latitude(BigDecimal.ONE).longitude(BigDecimal.ONE).build();
        ParkingSlot slot = ParkingSlot.builder().id(2L).lot(lot).slotNumber("S-01").build();
        return Booking.builder()
                .id(100L).bookingCode("CODE-123").lot(lot).slot(slot).user(driver)
                .vehiclePlate("B-123").totalPrice(BigDecimal.TEN)
                .status(status).startTime(start).endTime(end).build();
    }

    @Test
    void checkIn_validWithinWindow_succeeds() {
        Instant now = Instant.now();
        Booking b = sampleBooking(2L, BookingStatus.CONFIRMED, now.plus(5, ChronoUnit.MINUTES), now.plus(2, ChronoUnit.HOURS));
        when(bookingRepository.findByBookingCode("CODE-123")).thenReturn(Optional.of(b));
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse res = bookingService.checkIn(2L, "CODE-123");

        assertThat(res.status()).isEqualTo(BookingStatus.CHECKED_IN);
        assertThat(res.checkedInAt()).isNotNull();
    }

    @Test
    void checkIn_alreadyCheckedIn_throwsConflict() {
        Instant now = Instant.now();
        Booking b = sampleBooking(2L, BookingStatus.CHECKED_IN, now.minus(10, ChronoUnit.MINUTES), now.plus(2, ChronoUnit.HOURS));
        when(bookingRepository.findByBookingCode("CODE-123")).thenReturn(Optional.of(b));

        assertThatThrownBy(() -> bookingService.checkIn(2L, "CODE-123"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void checkIn_tooEarly_throwsBadRequest() {
        Instant now = Instant.now();
        Booking b = sampleBooking(2L, BookingStatus.CONFIRMED, now.plus(3, ChronoUnit.HOURS), now.plus(5, ChronoUnit.HOURS));
        when(bookingRepository.findByBookingCode("CODE-123")).thenReturn(Optional.of(b));

        assertThatThrownBy(() -> bookingService.checkIn(2L, "CODE-123"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void checkIn_wrongOwner_throwsForbidden() {
        Instant now = Instant.now();
        Booking b = sampleBooking(2L, BookingStatus.CONFIRMED, now.plus(5, ChronoUnit.MINUTES), now.plus(2, ChronoUnit.HOURS));
        when(bookingRepository.findByBookingCode("CODE-123")).thenReturn(Optional.of(b));

        assertThatThrownBy(() -> bookingService.checkIn(99L, "CODE-123"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void checkIn_notFound_throwsNotFound() {
        when(bookingRepository.findByBookingCode("UNKNOWN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.checkIn(2L, "UNKNOWN"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void closeExpiredAndCompletedBookings_updatesBoth() {
        when(bookingRepository.expirePastConfirmedBookings(any())).thenReturn(2);
        when(bookingRepository.completePastCheckedInBookings(any())).thenReturn(3);

        int count = bookingService.closeExpiredAndCompletedBookings();

        assertThat(count).isEqualTo(5);
        verify(bookingRepository).expirePastConfirmedBookings(any());
        verify(bookingRepository).completePastCheckedInBookings(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void getMyBookings_andGetOwnerBookings_returnPages() {
        Instant now = Instant.now();
        Booking b = sampleBooking(2L, BookingStatus.CONFIRMED, now.plus(1, ChronoUnit.HOURS), now.plus(2, ChronoUnit.HOURS));
        when(bookingRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(b)));

        assertThat(bookingService.getMyBookings(10L, BookingStatus.CONFIRMED, null, null, "startTime", "asc", 0, 10).content())
                .hasSize(1);
        assertThat(bookingService.getOwnerBookings(2L, 1L, BookingStatus.CONFIRMED, LocalDate.now(), 0, 5).content())
                .hasSize(1);
    }
}
