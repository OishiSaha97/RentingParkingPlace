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
                b.getLotId(),
                b.getLotName(),
                b.getLotAddress(),
                b.getLotCity(),
                b.getLotLatitude(),
                b.getLotLongitude(),
                b.getSlotId(),
                b.getSlotNumber(),
                b.getUserId(),
                b.getDriverName(),
                b.getDriverEmail(),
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
