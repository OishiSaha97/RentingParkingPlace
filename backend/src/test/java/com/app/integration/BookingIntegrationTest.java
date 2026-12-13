package com.app.integration;

import com.app.dto.request.BookingRequest;
import com.app.dto.response.BookingResponse;
import com.app.entity.*;
import com.app.exception.ConflictException;
import com.app.repository.LotRepository;
import com.app.repository.SlotRepository;
import com.app.repository.UserRepository;
import com.app.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class BookingIntegrationTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Autowired private BookingService bookingService;
    @Autowired private UserRepository userRepository;
    @Autowired private LotRepository lotRepository;
    @Autowired private SlotRepository slotRepository;

    @Test
    void concurrentLastSlotBooking_onlyOneSucceeds_andBackToBackAllowed() throws Exception {
        User owner = userRepository.save(User.builder()
                .fullName("Owner Conc").email("owner.conc@parking.test")
                .passwordHash("hash").role(Role.OWNER).enabled(true).build());
        User driver1 = userRepository.save(User.builder()
                .fullName("Driver 1").email("d1.conc@parking.test")
                .passwordHash("hash").role(Role.DRIVER).enabled(true).build());
        User driver2 = userRepository.save(User.builder()
                .fullName("Driver 2").email("d2.conc@parking.test")
                .passwordHash("hash").role(Role.DRIVER).enabled(true).build());

        ParkingLot lot = lotRepository.save(ParkingLot.builder()
                .ownerId(owner.getId()).ownerName(owner.getFullName())
                .name("Single Slot Lot").address("Addr").city("Berlin")
                .latitude(new BigDecimal("52.52")).longitude(new BigDecimal("13.40"))
                .pricePerHour(new BigDecimal("2.00")).open24h(true)
                .status(LotStatus.APPROVED).build());
        slotRepository.save(ParkingSlot.builder().lotId(lot.getId()).ownerId(owner.getId()).slotNumber("S-01").active(true).build());

        Instant start = Instant.now().plus(3, ChronoUnit.HOURS).truncatedTo(ChronoUnit.MINUTES);
        Instant end = start.plus(2, ChronoUnit.HOURS);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);

        Callable<Boolean> task1 = () -> {
            ready.countDown();
            go.await();
            try {
                bookingService.createBooking(driver1.getId(), new BookingRequest(lot.getId(), start, end, "B-111"));
                return true;
            } catch (ConflictException e) {
                return false;
            }
        };
        Callable<Boolean> task2 = () -> {
            ready.countDown();
            go.await();
            try {
                bookingService.createBooking(driver2.getId(), new BookingRequest(lot.getId(), start, end, "B-222"));
                return true;
            } catch (ConflictException e) {
                return false;
            }
        };

        Future<Boolean> f1 = pool.submit(task1);
        Future<Boolean> f2 = pool.submit(task2);
        ready.await();
        go.countDown();

        List<Boolean> outcomes = new ArrayList<>();
        outcomes.add(f1.get(10, TimeUnit.SECONDS));
        outcomes.add(f2.get(10, TimeUnit.SECONDS));
        pool.shutdown();

        assertThat(outcomes).containsExactlyInAnyOrder(true, false);

        // Back-to-back booking starting at `end` must be allowed
        BookingResponse backToBack = bookingService.createBooking(
                driver1.getId(),
                new BookingRequest(lot.getId(), end, end.plus(1, ChronoUnit.HOURS), "B-333")
        );
        assertThat(backToBack.id()).isNotNull();
    }
}
