package com.app.config;

import com.app.entity.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertCallback;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class MongoEntityCallback implements BeforeConvertCallback<Object> {

    private final SequenceGeneratorService sequenceGenerator;

    @Override
    public Object onBeforeConvert(Object entity, String collection) {
        Instant now = Instant.now();

        if (entity instanceof User u) {
            if (u.getId() == null) u.setId(sequenceGenerator.generateSequence("users_seq"));
            if (u.getCreatedAt() == null) u.setCreatedAt(now);
        } else if (entity instanceof RefreshToken rt) {
            if (rt.getId() == null) rt.setId(sequenceGenerator.generateSequence("refresh_tokens_seq"));
            if (rt.getCreatedAt() == null) rt.setCreatedAt(now);
        } else if (entity instanceof UserSecurityQuestion sq) {
            if (sq.getId() == null) sq.setId(sequenceGenerator.generateSequence("user_security_questions_seq"));
            if (sq.getCreatedAt() == null) sq.setCreatedAt(now);
        } else if (entity instanceof PasswordResetToken prt) {
            if (prt.getId() == null) prt.setId(sequenceGenerator.generateSequence("password_reset_tokens_seq"));
            if (prt.getCreatedAt() == null) prt.setCreatedAt(now);
        } else if (entity instanceof ParkingLot lot) {
            if (lot.getId() == null) lot.setId(sequenceGenerator.generateSequence("parking_lots_seq"));
            if (lot.getCreatedAt() == null) lot.setCreatedAt(now);
            lot.setUpdatedAt(now);
        } else if (entity instanceof ParkingSlot slot) {
            if (slot.getId() == null) slot.setId(sequenceGenerator.generateSequence("parking_slots_seq"));
        } else if (entity instanceof LotImage img) {
            if (img.getId() == null) img.setId(sequenceGenerator.generateSequence("lot_images_seq"));
            if (img.getCreatedAt() == null) img.setCreatedAt(now);
        } else if (entity instanceof Booking booking) {
            if (booking.getId() == null) booking.setId(sequenceGenerator.generateSequence("bookings_seq"));
            if (booking.getCreatedAt() == null) booking.setCreatedAt(now);
        }

        return entity;
    }
}
