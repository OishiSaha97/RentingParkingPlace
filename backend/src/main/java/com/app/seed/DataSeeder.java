package com.app.seed;

import com.app.config.SequenceGeneratorService;
import com.app.entity.*;
import com.app.repository.LotRepository;
import com.app.repository.SlotRepository;
import com.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@Profile({"dev", "docker", "render"})
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final LotRepository lotRepository;
    private final SlotRepository slotRepository;
    private final PasswordEncoder passwordEncoder;
    private final SequenceGeneratorService sequenceGenerator;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() >= 5 && lotRepository.count() >= 7) {
            log.info("DataSeeder: existing seed data found, skipping");
            return;
        }
        seedUser("System Admin", "admin@parking.test", "Admin@123", Role.ADMIN, "+491510000001");
        User owner1 = seedUser("Owner One", "owner1@parking.test", "Owner@123", Role.OWNER, "+491510000002");
        User owner2 = seedUser("Owner Two", "owner2@parking.test", "Owner@123", Role.OWNER, "+491510000003");
        seedUser("Driver One", "driver1@parking.test", "Driver@123", Role.DRIVER, "+491510000004");
        seedUser("Driver Two", "driver2@parking.test", "Driver@123", Role.DRIVER, "+491510000005");

        seedLot(owner1, "Alexanderplatz Central Garage", "Underground parking right at Alexanderplatz.",
                "Alexanderplatz 1", "Berlin", "52.521918", "13.413215", "3.50",
                null, null, true, true, true, LotStatus.APPROVED, 15);
        seedLot(owner1, "Mitte EV Hub", "Modern lot with fast EV chargers.",
                "Friedrichstrasse 95", "Berlin", "52.520815", "13.387920", "4.00",
                LocalTime.of(6, 0), LocalTime.of(23, 0), false, true, true, LotStatus.APPROVED, 10);
        seedLot(owner1, "Spree Riverside Lot", "Affordable open-air parking near the river.",
                "Muehlenstrasse 45", "Berlin", "52.505600", "13.439700", "1.50",
                LocalTime.of(7, 0), LocalTime.of(22, 0), false, false, false, LotStatus.APPROVED, 20);
        seedLot(owner2, "Potsdamer Platz Underground", "24/7 secure covered garage.",
                "Potsdamer Platz 5", "Berlin", "52.509600", "13.376100", "4.50",
                null, null, true, true, false, LotStatus.APPROVED, 12);
        seedLot(owner2, "Tiergarten Park & Charge", "Quiet parking near Tiergarten.",
                "Strasse des 17. Juni 10", "Berlin", "52.514500", "13.350100", "2.00",
                LocalTime.of(8, 0), LocalTime.of(20, 0), false, false, true, LotStatus.APPROVED, 8);
        seedLot(owner2, "Prenzlauer Berg Courtyard", "Small neighborhood parking lot.",
                "Schoenhauser Allee 80", "Berlin", "52.548900", "13.413700", "2.20",
                null, null, true, false, false, LotStatus.APPROVED, 5);
        seedLot(owner1, "Kreuzberg Pending Lot", "Newly submitted lot awaiting approval.",
                "Oranienstrasse 25", "Berlin", "52.501500", "13.421000", "2.80",
                LocalTime.of(8, 0), LocalTime.of(21, 0), false, true, false, LotStatus.PENDING, 8);

        log.info("DataSeeder: seed check completed");
    }

    private User seedUser(String fullName, String email, String rawPassword, Role role, String phone) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = User.builder()
                    .fullName(fullName)
                    .email(email)
                    .phone(phone)
                    .passwordHash(passwordEncoder.encode(rawPassword))
                    .role(role)
                    .enabled(true)
                    .build();
            log.info("Seeded user: {} ({})", email, role);
            return userRepository.save(user);
        });
    }

    private void seedLot(
            User owner,
            String name,
            String description,
            String address,
            String city,
            String lat,
            String lng,
            String price,
            LocalTime open,
            LocalTime close,
            boolean open24h,
            boolean covered,
            boolean evCharging,
            LotStatus status,
            int slotCount
    ) {
        if (lotRepository.existsByNameAndOwnerId(name, owner.getId())) {
            return;
        }
        ParkingLot lot = ParkingLot.builder()
                .ownerId(owner.getId())
                .ownerName(owner.getFullName())
                .name(name)
                .description(description)
                .address(address)
                .city(city)
                .latitude(new BigDecimal(lat))
                .longitude(new BigDecimal(lng))
                .pricePerHour(new BigDecimal(price))
                .openingTime(open)
                .closingTime(close)
                .open24h(open24h)
                .covered(covered)
                .evCharging(evCharging)
                .timezone("Europe/Berlin")
                .status(status)
                .build();
        lot = lotRepository.save(lot);

        long firstSlotId = sequenceGenerator.generateSequenceBatch("parking_slots_seq", slotCount);
        List<ParkingSlot> slots = new ArrayList<>(slotCount);
        for (int i = 1; i <= slotCount; i++) {
            slots.add(ParkingSlot.builder()
                    .id(firstSlotId + i - 1)
                    .lotId(lot.getId())
                    .ownerId(owner.getId())
                    .slotNumber(String.format("S-%02d", i))
                    .type(evCharging && i <= 2 ? SlotType.EV : SlotType.STANDARD)
                    .active(true)
                    .build());
        }
        slotRepository.saveAll(slots);
    }
}
