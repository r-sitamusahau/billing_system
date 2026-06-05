package com.utility.billing.controller;

import com.utility.billing.dto.request.MeterReadingRequest;
import com.utility.billing.dto.response.ApiResponse;
import com.utility.billing.dto.response.MeterReadingResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.service.MeterReadingService;
import com.utility.billing.util.AppConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


/**
 * REST controller for meter reading capture and management.
 */
@RestController
@RequestMapping("/api/v1/readings")
@RequiredArgsConstructor
@Tag(name = "Meter Readings", description = "OPERATOR only — capture consumption readings")
@SecurityRequirement(name = "Bearer Authentication")
public class MeterReadingController {

    private final MeterReadingService meterReadingService;

    @PostMapping
    @PreAuthorize("hasRole('OPERATOR')")
    @Operation(
            summary = "[OPERATOR] Capture meter reading",
            description = "**Who can perform:** OPERATOR\n\nRules: meter ACTIVE, current > previous, one per month/year, readingDate >= installationDate. PREPAID: auto-deducts balance."
    )
    public ResponseEntity<ApiResponse<MeterReadingResponse>> create(@Valid @RequestBody MeterReadingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Reading captured", meterReadingService.create(request)));
    }

    @GetMapping
    @PreAuthorize("hasRole('OPERATOR')")
    @Operation(summary = "[OPERATOR] List all readings")
    public ResponseEntity<ApiResponse<PageResponse<MeterReadingResponse>>> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "readingDate") String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(meterReadingService.findAll(page, size, sortBy, sortDir)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('OPERATOR')")
    @Operation(summary = "[OPERATOR] Get reading by ID")
    public ResponseEntity<ApiResponse<MeterReadingResponse>> findById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(meterReadingService.findById(id)));
    }

    @GetMapping("/meter/{meterId}")
    @PreAuthorize("hasRole('OPERATOR')")
    @Operation(summary = "[OPERATOR] Get readings by meter")
    public ResponseEntity<ApiResponse<PageResponse<MeterReadingResponse>>> findByMeter(
            @PathVariable String meterId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "readingDate") String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(meterReadingService.findByMeter(meterId, page, size, sortBy, sortDir)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OPERATOR')")
    @Operation(summary = "[OPERATOR] Update reading")
    public ResponseEntity<ApiResponse<MeterReadingResponse>> update(@PathVariable String id, @Valid @RequestBody MeterReadingRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Reading updated", meterReadingService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('OPERATOR')")
    @Operation(summary = "[OPERATOR] Delete reading")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        meterReadingService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Reading deleted", null));
    }
}
