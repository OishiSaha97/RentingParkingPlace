package com.app.controller;

import com.app.dto.response.AvailabilityResponse;
import com.app.dto.response.LotDetailResponse;
import com.app.dto.response.LotSearchItemResponse;
import com.app.dto.response.PageResponse;
import com.app.exception.ApiError;
import com.app.service.BookingService;
import com.app.service.LotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/lots")
@RequiredArgsConstructor
@Tag(name = "Public Parking Lots", description = "Search nearby approved parking lots and view lot details")
public class LotController {

    private final LotService lotService;
    private final BookingService bookingService;

    @Operation(summary = "Search nearby approved parking lots")
    @ApiResponse(responseCode = "200", description = "Paginated list of matching approved lots")
    @GetMapping
    public ResponseEntity<PageResponse<LotSearchItemResponse>> searchLots(
            @RequestParam(defaultValue = "52.5200") double lat,
            @RequestParam(defaultValue = "13.4050") double lng,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean covered,
            @RequestParam(required = false) Boolean evCharging,
            @RequestParam(required = false) Boolean open24h,
            @RequestParam(defaultValue = "distance") String sort,
            @RequestParam(defaultValue = "asc") String dir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(lotService.searchNearby(
                lat, lng, radiusKm, q, minPrice, maxPrice, covered, evCharging, open24h, sort, dir, page, size
        ));
    }

    @Operation(summary = "Get public details of an approved parking lot")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lot details"),
            @ApiResponse(responseCode = "404", description = "Lot not found or not approved", content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<LotDetailResponse> getLotDetail(@PathVariable Long id) {
        return ResponseEntity.ok(lotService.getPublicLotDetail(id));
    }

    @Operation(summary = "Check free slot count for a lot in a time range")
    @GetMapping("/{id}/availability")
    public ResponseEntity<AvailabilityResponse> getAvailability(
            @PathVariable Long id,
            @RequestParam java.time.Instant start,
            @RequestParam java.time.Instant end
    ) {
        return ResponseEntity.ok(bookingService.getAvailability(id, start, end));
    }
}
