package com.app.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private LotRepository lotRepository;
    @Mock private LotService lotService;
    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;

    private AdminService adminService;

    @BeforeEach
    void setUp() {
        adminService = new AdminService(lotRepository, lotService, userRepository, refreshTokenRepository);
    }

    @Test
    void disableUser_revokesAllRefreshTokens() {
        User user = User.builder().id(5L).fullName("Driver").email("d@parking.test").role(Role.DRIVER).enabled(true).build();
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserResponse res = adminService.updateUserStatus(5L, false);

        assertThat(res.enabled()).isFalse();
        verify(refreshTokenRepository).revokeAllByUserId(5L);
    }

    @Test
    void listLots_andApproveReject() {
        ParkingLot lot = ParkingLot.builder().id(1L).name("Lot").status(LotStatus.PENDING).build();
        when(lotRepository.findPendingForAdmin(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(lot)));
        when(lotService.toLotResponseWithStats(lot)).thenReturn(
                new LotResponse(1L, 2L, "Owner", "Lot", null, "Addr", "Berlin",
                        null, null, null, null, null, true, false, false, "Europe/Berlin",
                        LotStatus.APPROVED, null, false, null, 5, 5, List.of(), null, null)
        );

        PageResponse<LotResponse> page = adminService.listLots(null, 0, 10);
        assertThat(page.content()).hasSize(1);

        when(lotRepository.findById(1L)).thenReturn(Optional.of(lot));
        when(lotRepository.save(lot)).thenReturn(lot);
        adminService.approveLot(1L);
        assertThat(lot.getStatus()).isEqualTo(LotStatus.APPROVED);

        adminService.rejectLot(1L, "Incomplete photos");
        assertThat(lot.getStatus()).isEqualTo(LotStatus.REJECTED);
        assertThat(lot.getRejectReason()).isEqualTo("Incomplete photos");

        assertThatThrownBy(() -> adminService.rejectLot(1L, " "))
                .isInstanceOf(BadRequestException.class);
        when(lotRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> adminService.approveLot(99L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void approveAndRejectPendingChanges_updatesOrDiscardsChanges() {
        String pendingJson = """
                {"name":"New Name","description":"D","address":"New Addr","city":"Berlin",
                "latitude":52.52,"longitude":13.40,"pricePerHour":3.50,"open24h":true,
                "covered":true,"evCharging":true,"timezone":"Europe/Berlin"}
                """;
        ParkingLot lot = ParkingLot.builder()
                .id(5L).name("Old Name").status(LotStatus.APPROVED)
                .hasPendingChanges(true).pendingChangesJson(pendingJson).build();
        when(lotRepository.findById(5L)).thenReturn(Optional.of(lot));
        when(lotRepository.save(lot)).thenReturn(lot);
        when(lotService.toLotResponseWithStats(lot)).thenReturn(
                new LotResponse(5L, 2L, "Owner", "New Name", "D", "New Addr", "Berlin",
                        null, null, null, null, null, true, true, true, "Europe/Berlin",
                        LotStatus.APPROVED, null, false, null, 5, 5, List.of(), null, null)
        );

        adminService.approveLot(5L);
        assertThat(lot.getName()).isEqualTo("New Name");
        assertThat(lot.isHasPendingChanges()).isFalse();
        assertThat(lot.getPendingChangesJson()).isNull();

        lot.setHasPendingChanges(true);
        lot.setPendingChangesJson(pendingJson);
        adminService.rejectLot(5L, "Invalid price");
        assertThat(lot.getStatus()).isEqualTo(LotStatus.APPROVED);
        assertThat(lot.isHasPendingChanges()).isFalse();
        assertThat(lot.getRejectReason()).isEqualTo("Invalid price");
    }

    @Test
    @SuppressWarnings("unchecked")
    void listUsers_returnsPaginatedUsers() {
        User u = User.builder().id(1L).fullName("Alice").email("a@parking.test").role(Role.DRIVER).enabled(true).build();
        when(userRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(u)));

        PageResponse<UserResponse> res = adminService.listUsers(" alice ", Role.DRIVER, 0, 10);
        assertThat(res.content()).hasSize(1);
        assertThat(res.content().get(0).email()).isEqualTo("a@parking.test");
    }
}
