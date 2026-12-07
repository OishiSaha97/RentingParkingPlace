package com.app.mapper;

import com.app.dto.request.LotRequest;
import com.app.dto.response.LotDetailResponse;
import com.app.dto.response.LotImageResponse;
import com.app.dto.response.LotResponse;
import com.app.dto.response.LotSearchItemResponse;
import com.app.dto.response.SlotResponse;
import com.app.entity.LotImage;
import com.app.entity.ParkingLot;
import com.app.entity.ParkingSlot;
import com.app.repository.LotRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LotMapper {

    private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    public LotImageResponse toImageResponse(LotImage img) {
        return new LotImageResponse(
                img.getId(),
                img.getFileName(),
                img.getOriginalName(),
                img.getContentType(),
                img.getSizeBytes(),
                "/api/v1/files/" + img.getFileName(),
                img.getCreatedAt()
        );
    }

    public SlotResponse toSlotResponse(ParkingSlot slot) {
        return new SlotResponse(
                slot.getId(),
                slot.getSlotNumber(),
                slot.getType(),
                slot.isActive()
        );
    }

    public LotResponse toLotResponse(ParkingLot lot, int totalSlots, int activeSlots, List<LotImage> images) {
        LotRequest pendingChanges = null;
        if (lot.isHasPendingChanges() && lot.getPendingChangesJson() != null) {
            try {
                pendingChanges = MAPPER.readValue(lot.getPendingChangesJson(), LotRequest.class);
            } catch (Exception ignored) {
            }
        }
        return new LotResponse(
                lot.getId(),
                lot.getOwner().getId(),
                lot.getOwner().getFullName(),
                lot.getName(),
                lot.getDescription(),
                lot.getAddress(),
                lot.getCity(),
                lot.getLatitude(),
                lot.getLongitude(),
                lot.getPricePerHour(),
                lot.getOpeningTime(),
                lot.getClosingTime(),
                lot.isOpen24h(),
                lot.isCovered(),
                lot.isEvCharging(),
                lot.getTimezone(),
                lot.getStatus(),
                lot.getRejectReason(),
                lot.isHasPendingChanges(),
                pendingChanges,
                totalSlots,
                activeSlots,
                images.stream().map(this::toImageResponse).toList(),
                lot.getCreatedAt(),
                lot.getUpdatedAt()
        );
    }

    public LotSearchItemResponse toSearchItem(LotRepository.LotSearchProjection p) {
        String imageUrl = p.getMainImageFileName() != null
                ? "/api/v1/files/" + p.getMainImageFileName()
                : null;
        double roundedDist = p.getDistanceKm() != null
                ? Math.round(p.getDistanceKm() * 100.0) / 100.0
                : 0.0;
        return new LotSearchItemResponse(
                p.getId(),
                p.getName(),
                p.getAddress(),
                p.getCity(),
                p.getLatitude(),
                p.getLongitude(),
                p.getPricePerHour(),
                Boolean.TRUE.equals(p.getCovered()),
                Boolean.TRUE.equals(p.getEvCharging()),
                Boolean.TRUE.equals(p.getOpen24h()),
                roundedDist,
                p.getTotalSlots() != null ? p.getTotalSlots() : 0,
                p.getAvailableSlotsNow() != null ? p.getAvailableSlotsNow() : 0,
                imageUrl
        );
    }

    public LotDetailResponse toDetailResponse(ParkingLot lot, int totalSlots, int availableNow, List<LotImage> images) {
        return new LotDetailResponse(
                lot.getId(),
                lot.getName(),
                lot.getDescription(),
                lot.getAddress(),
                lot.getCity(),
                lot.getLatitude(),
                lot.getLongitude(),
                lot.getPricePerHour(),
                lot.getOpeningTime(),
                lot.getClosingTime(),
                lot.isOpen24h(),
                lot.isCovered(),
                lot.isEvCharging(),
                lot.getTimezone(),
                totalSlots,
                availableNow,
                images.stream().map(this::toImageResponse).toList()
        );
    }
}
