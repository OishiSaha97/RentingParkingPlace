package com.app.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;

@Document(collection = "parking_lots")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParkingLot {

    @Id
    private Long id;

    @Indexed
    private Long ownerId;

    private String ownerName;

    private String name;

    private String description;

    private String address;

    private String city;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private BigDecimal pricePerHour;

    private LocalTime openingTime;

    private LocalTime closingTime;

    @Builder.Default
    private boolean open24h = false;

    @Builder.Default
    private boolean covered = false;

    @Builder.Default
    private boolean evCharging = false;

    @Builder.Default
    private String timezone = "Europe/Berlin";

    @Indexed
    @Builder.Default
    private LotStatus status = LotStatus.PENDING;

    private String rejectReason;

    @Builder.Default
    private boolean hasPendingChanges = false;

    private String pendingChangesJson;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();

    @Version
    private Long version;
}
