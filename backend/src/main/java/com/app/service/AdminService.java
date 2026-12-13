package com.app.service;

import com.app.dto.request.LotRequest;
import com.app.dto.response.LotResponse;
import com.app.dto.response.PageResponse;
import com.app.dto.response.UserResponse;
import com.app.entity.LotStatus;
import com.app.entity.ParkingLot;
import com.app.entity.Role;
import com.app.entity.User;
import com.app.exception.BadRequestException;
import com.app.exception.NotFoundException;
import com.app.repository.LotRepository;
import com.app.repository.RefreshTokenRepository;
import com.app.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    private final LotRepository lotRepository;
    private final LotService lotService;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    public PageResponse<LotResponse> listLots(LotStatus status, int page, int size) {
        LotStatus effectiveStatus = status != null ? status : LotStatus.PENDING;
        int safeSize = LotService.normalizePageSize(size);
        PageRequest pageable = PageRequest.of(Math.max(0, page), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ParkingLot> lots = effectiveStatus == LotStatus.PENDING
                ? lotRepository.findPendingForAdmin(pageable)
                : lotRepository.findByStatus(effectiveStatus, pageable);
        return PageResponse.from(lots.map(lotService::toLotResponseWithStats));
    }

    public LotResponse approveLot(Long lotId) {
        ParkingLot lot = lotRepository.findById(lotId)
                .filter(l -> l.getStatus() != LotStatus.DELETED)
                .orElseThrow(() -> new NotFoundException("Parking lot not found"));

        if (lot.isHasPendingChanges() && lot.getPendingChangesJson() != null) {
            try {
                LotRequest changes = JSON_MAPPER.readValue(lot.getPendingChangesJson(), LotRequest.class);
                lot.setName(changes.name());
                lot.setDescription(changes.description());
                lot.setAddress(changes.address());
                lot.setCity(changes.city());
                lot.setLatitude(changes.latitude());
                lot.setLongitude(changes.longitude());
                lot.setPricePerHour(changes.pricePerHour());
                lot.setOpen24h(changes.open24h());
                lot.setOpeningTime(changes.open24h() ? null : changes.openingTime());
                lot.setClosingTime(changes.open24h() ? null : changes.closingTime());
                lot.setCovered(changes.covered());
                lot.setEvCharging(changes.evCharging());
                lot.setTimezone(changes.timezone());
            } catch (Exception e) {
                throw new IllegalStateException("Failed to apply pending lot changes", e);
            }
            lot.setHasPendingChanges(false);
            lot.setPendingChangesJson(null);
        }

        lot.setStatus(LotStatus.APPROVED);
        lot.setRejectReason(null);
        return lotService.toLotResponseWithStats(lotRepository.save(lot));
    }

    public LotResponse rejectLot(Long lotId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("Reject reason is required");
        }
        ParkingLot lot = lotRepository.findById(lotId)
                .filter(l -> l.getStatus() != LotStatus.DELETED)
                .orElseThrow(() -> new NotFoundException("Parking lot not found"));

        if (lot.isHasPendingChanges()) {
            lot.setHasPendingChanges(false);
            lot.setPendingChangesJson(null);
            lot.setRejectReason(reason.trim());
        } else {
            lot.setStatus(LotStatus.REJECTED);
            lot.setRejectReason(reason.trim());
        }
        return lotService.toLotResponseWithStats(lotRepository.save(lot));
    }

    public PageResponse<UserResponse> listUsers(String q, Role role, int page, int size) {
        int safeSize = LotService.normalizePageSize(size);
        Page<User> users = userRepository.searchUsers(
                q,
                role,
                PageRequest.of(Math.max(0, page), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PageResponse.from(users.map(AuthService::toUserResponse));
    }

    public UserResponse updateUserStatus(Long userId, boolean enabled) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.setEnabled(enabled);
        user = userRepository.save(user);
        if (!enabled) {
            refreshTokenRepository.revokeAllByUserId(userId);
        }
        return AuthService.toUserResponse(user);
    }
}
