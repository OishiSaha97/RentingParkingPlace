package com.app.controller;

import com.app.dto.request.BookingRequest;
import com.app.dto.response.BookingResponse;
import com.app.dto.response.PageResponse;
import com.app.entity.BookingStatus;
import com.app.exception.ApiError;
import com.app.security.UserPrincipal;
import com.app.service.BookingService;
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

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/bookings")
@PreAuthorize("hasRole('DRIVER')")
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Driver parking reservations and QR codes")
public class BookingController {

    private final BookingService bookingService;

    @Operation(summary = "Create a new parking booking")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Booking confirmed"),
            @ApiResponse(responseCode = "400", description = "Validation or business rule error", content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "No free slot available", content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody BookingRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createBooking(principal.getId(), request));
    }

    @Operation(summary = "List driver's own bookings")
    @GetMapping("/my")
    public ResponseEntity<PageResponse<BookingResponse>> getMyBookings(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "startTime") String sort,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(bookingService.getMyBookings(
                principal.getId(), status, from, to, sort, dir, page, size
        ));
    }

    @Operation(summary = "Get details of a specific own booking")
    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getMyBooking(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(bookingService.getMyBooking(principal.getId(), id));
    }

    @Operation(summary = "Cancel a confirmed booking (subject to cut-off rule)")
    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(bookingService.cancelBooking(principal.getId(), id));
    }

    @Operation(summary = "Get QR code PNG for an own booking")
    @GetMapping(value = "/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getBookingQr(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        byte[] png = bookingService.getBookingQrPng(principal.getId(), id);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
    }
}
