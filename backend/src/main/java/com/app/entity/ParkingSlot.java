package com.app.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "parking_slots")
@CompoundIndex(name = "uk_parking_slots_lot_number", def = "{'lotId': 1, 'slotNumber': 1}", unique = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParkingSlot {

    @Id
    private Long id;

    @Indexed
    private Long lotId;

    @Indexed
    private Long ownerId;

    private String slotNumber;

    @Builder.Default
    private SlotType type = SlotType.STANDARD;

    @Builder.Default
    private boolean active = true;
}
