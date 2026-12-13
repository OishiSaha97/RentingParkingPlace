package com.app.integration;

import com.app.dto.response.LotSearchItemResponse;
import com.app.dto.response.PageResponse;
import com.app.entity.*;
import com.app.repository.LotRepository;
import com.app.repository.SlotRepository;
import com.app.repository.UserRepository;
import com.app.service.LotService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class LotRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Autowired private LotService lotService;
    @Autowired private UserRepository userRepository;
    @Autowired private LotRepository lotRepository;
    @Autowired private SlotRepository slotRepository;

    @Test
    void searchNearby_filtersSortsAndPaginates() {
        User owner = userRepository.save(User.builder()
                .fullName("Owner Test").email("owner.search@parking.test")
                .passwordHash("hash").role(Role.OWNER).enabled(true).build());

        ParkingLot nearCoveredEv = lotRepository.save(ParkingLot.builder()
                .ownerId(owner.getId()).ownerName(owner.getFullName())
                .name("Near EV Garage").address("Addr 1").city("Berlin")
                .latitude(new BigDecimal("52.5205")).longitude(new BigDecimal("13.4055"))
                .pricePerHour(new BigDecimal("4.00")).open24h(true).covered(true).evCharging(true)
                .status(LotStatus.APPROVED).build());
        slotRepository.save(ParkingSlot.builder().lotId(nearCoveredEv.getId()).ownerId(owner.getId()).slotNumber("S-01").active(true).build());

        ParkingLot pendingLot = lotRepository.save(ParkingLot.builder()
                .ownerId(owner.getId()).ownerName(owner.getFullName())
                .name("Pending Lot").address("Addr 2").city("Berlin")
                .latitude(new BigDecimal("52.5201")).longitude(new BigDecimal("13.4051"))
                .pricePerHour(new BigDecimal("1.00")).open24h(true)
                .status(LotStatus.PENDING).build());
        slotRepository.save(ParkingSlot.builder().lotId(pendingLot.getId()).ownerId(owner.getId()).slotNumber("S-01").active(true).build());

        PageResponse<LotSearchItemResponse> res = lotService.searchNearby(
                52.5200, 13.4050, 5.0, "EV", null, new BigDecimal("5.00"),
                true, true, true, "price", "asc", 0, 10
        );

        assertThat(res.content()).hasSize(1);
        assertThat(res.content().get(0).name()).isEqualTo("Near EV Garage");
        assertThat(res.content().get(0).availableSlotsNow()).isEqualTo(1);
    }
}
