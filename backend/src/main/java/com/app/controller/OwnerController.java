package com.app.controller;

import com.app.dto.request.CheckInRequest;
import com.app.dto.request.LotRequest;
import com.app.dto.request.SlotCreateRequest;
import com.app.dto.request.SlotUpdateRequest;
import com.app.dto.response.*;
import com.app.entity.BookingStatus;
import com.app.entity.LotStatus;
import com.app.exception.ApiError;
import com.app.security.UserPrincipal;
import com.app.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/owner")
@PreAuthorize("hasRole('OWNER')")
@RequiredArgsConstructor
@Tag(name = "Owner", description = "Manage parking lots, slots, and images")
public class OwnerController {

    private final LotService lotService;
    private final SlotService slotService;
    private final FileStorageService fileStorageService;
    private final BookingService bookingService;
    private final DashboardService dashboardService;

    @Operation(summary = "Create a new parking lot with auto-generated slots")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Lot created (status PENDING)"),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/lots")
    public ResponseEntity<LotResponse> createLot(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody LotRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lotService.createLot(principal.getId(), request));
    }

    @Operation(summary = "List owner's parking lots")
    @GetMapping("/lots")
    public ResponseEntity<PageResponse<LotResponse>> listOwnLots(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) LotStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(lotService.listOwnerLots(principal.getId(), status, page, size));
    }

    @Operation(summary = "Get a single owned parking lot")
    @GetMapping("/lots/{id}")
    public ResponseEntity<LotResponse> getOwnLot(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(lotService.getOwnerLot(principal.getId(), id));
    }

    @Operation(summary = "Update an owned parking lot")
    @PutMapping("/lots/{id}")
    public ResponseEntity<LotResponse> updateLot(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody LotRequest request
    ) {
        return ResponseEntity.ok(lotService.updateLot(principal.getId(), id, request));
    }

    @Operation(summary = "Soft delete an owned parking lot")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Lot deleted"),
            @ApiResponse(responseCode = "409", description = "Lot has future active bookings", content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @DeleteMapping("/lots/{id}")
    public ResponseEntity<Void> deleteLot(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        lotService.deleteLot(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Upload an image for an owned parking lot (max 5, JPG/PNG/WEBP, max 5MB)")
    @PostMapping(value = "/lots/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<LotImageResponse> uploadImage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(fileStorageService.uploadImage(principal.getId(), id, file));
    }

    @Operation(summary = "Delete an image from an owned parking lot")
    @DeleteMapping("/lots/{id}/images/{imageId}")
    public ResponseEntity<Void> deleteImage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long imageId
    ) {
        fileStorageService.deleteImage(principal.getId(), id, imageId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "List slots of an owned parking lot")
    @GetMapping("/lots/{id}/slots")
    public ResponseEntity<List<SlotResponse>> listSlots(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(slotService.listSlots(principal.getId(), id));
    }

    @Operation(summary = "Add a slot to an owned parking lot")
    @PostMapping("/lots/{id}/slots")
    public ResponseEntity<SlotResponse> addSlot(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody SlotCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(slotService.addSlot(principal.getId(), id, request));
    }

    @Operation(summary = "Update a slot's type or active status")
    @PatchMapping("/slots/{slotId}")
    public ResponseEntity<SlotResponse> updateSlot(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long slotId,
            @Valid @RequestBody SlotUpdateRequest request
    ) {
        return ResponseEntity.ok(slotService.updateSlot(principal.getId(), slotId, request));
    }

    @Operation(summary = "Get owner dashboard statistics")
    @GetMapping("/dashboard")
    public ResponseEntity<OwnerDashboardResponse> getDashboard(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(dashboardService.getOwnerDashboard(principal.getId()));
    }

    @Operation(summary = "List bookings for owner's parking lots")
    @GetMapping("/bookings")
    public ResponseEntity<PageResponse<BookingResponse>> listOwnerBookings(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long lotId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) java.time.LocalDate date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(bookingService.getOwnerBookings(
                principal.getId(), lotId, status, date, page, size
        ));
    }

    @Operation(summary = "Check in a booking by bookingCode")
    @PostMapping("/bookings/check-in")
    public ResponseEntity<BookingResponse> checkIn(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CheckInRequest request
    ) {
        return ResponseEntity.ok(bookingService.checkIn(principal.getId(), request.bookingCode()));
    }
}
