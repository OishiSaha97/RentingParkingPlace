package com.app.controller;

import com.app.dto.request.RejectLotRequest;
import com.app.dto.request.UserStatusRequest;
import com.app.dto.response.LotResponse;
import com.app.dto.response.PageResponse;
import com.app.dto.response.UserResponse;
import com.app.entity.LotStatus;
import com.app.entity.Role;
import com.app.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Parking lot approval and user management")
public class AdminController {

    private final AdminService adminService;

    @Operation(summary = "List parking lots by status (default PENDING)")
    @GetMapping("/lots")
    public ResponseEntity<PageResponse<LotResponse>> listLots(
            @RequestParam(defaultValue = "PENDING") LotStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminService.listLots(status, page, size));
    }

    @Operation(summary = "Approve a parking lot")
    @PatchMapping("/lots/{id}/approve")
    public ResponseEntity<LotResponse> approveLot(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.approveLot(id));
    }

    @Operation(summary = "Reject a parking lot with a reason")
    @PatchMapping("/lots/{id}/reject")
    public ResponseEntity<LotResponse> rejectLot(
            @PathVariable Long id,
            @Valid @RequestBody RejectLotRequest request
    ) {
        return ResponseEntity.ok(adminService.rejectLot(id, request.reason()));
    }

    @Operation(summary = "Search and list users")
    @GetMapping("/users")
    public ResponseEntity<PageResponse<UserResponse>> listUsers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Role role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminService.listUsers(q, role, page, size));
    }

    @Operation(summary = "Enable or disable a user")
    @PatchMapping("/users/{id}/status")
    public ResponseEntity<UserResponse> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody UserStatusRequest request
    ) {
        return ResponseEntity.ok(adminService.updateUserStatus(id, request.enabled()));
    }
}
