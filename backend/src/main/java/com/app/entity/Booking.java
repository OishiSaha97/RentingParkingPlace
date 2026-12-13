package com.app.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

@Document(collection = "bookings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {

    @Id
    private Long id;

    @Indexed(unique = true)
    private String bookingCode;

    @Indexed
    private Long userId;

    private String driverName;

    private String driverEmail;

    @Indexed
    private Long lotId;

    private String lotName;

    private String lotAddress;

    private String lotCity;

    private BigDecimal lotLatitude;

    private BigDecimal lotLongitude;

    @Indexed
    private Long ownerId;

    @Indexed
    private Long slotId;

    private String slotNumber;

    private String vehiclePlate;

    @Indexed
    private Instant startTime;

    @Indexed
    private Instant endTime;

    private BigDecimal totalPrice;

    @Indexed
    @Builder.Default
    private BookingStatus status = BookingStatus.CONFIRMED;

    @Builder.Default
    private Instant createdAt = Instant.now();

    private Instant cancelledAt;

    private Instant checkedInAt;

    @Version
    private Long version;
}
