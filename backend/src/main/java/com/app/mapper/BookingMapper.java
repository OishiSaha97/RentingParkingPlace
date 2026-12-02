package com.app.mapper;

import com.app.dto.response.BookingResponse;
import com.app.entity.Booking;
import org.springframework.stereotype.Component;

@Component
public class BookingMapper {

    public BookingResponse toResponse(Booking b) {
        return new BookingResponse(
                b.getId(),
                b.getBookingCode(),
                b.getLot().getId(),
                b.getLot().getName(),
                b.getLot().getAddress(),
                b.getLot().getCity(),
                b.getLot().getLatitude(),
                b.getLot().getLongitude(),
                b.getSlot().getId(),
                b.getSlot().getSlotNumber(),
                b.getUser().getId(),
                b.getUser().getFullName(),
                b.getUser().getEmail(),
                b.getVehiclePlate(),
                b.getStartTime(),
                b.getEndTime(),
                b.getTotalPrice(),
                b.getStatus(),
                b.getCreatedAt(),
                b.getCancelledAt(),
                b.getCheckedInAt()
        );
    }
}
