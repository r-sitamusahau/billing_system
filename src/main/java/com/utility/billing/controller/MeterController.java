package com.utility.billing.controller;

import com.utility.billing.dto.request.MeterRequest;
import com.utility.billing.dto.response.ApiResponse;
import com.utility.billing.dto.response.MeterResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.service.MeterService;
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
 * REST controller for utility meter management.
 */
@RestController
@RequestMapping("/api/v1/meters")
@RequiredArgsConstructor
@Tag(name = "Meters", description = "ADMIN + OPERATOR — assign POSTPAID or PREPAID meters")
@SecurityRequirement(name = "Bearer Authentication")
public class MeterController {

    private final MeterService meterService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    @Operation(
            summary = "[ADMIN, OPERATOR] Create meter",
            description = "**Who can perform:** ADMIN, OPERATOR\n\nSet billingModel: POSTPAID (monthly bills) or PREPAID (top-up balance)."
    )
    public ResponseEntity<ApiResponse<MeterResponse>> create(@Valid @RequestBody MeterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Meter created", meterService.create(request)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    @Operation(summary = "[ADMIN, OPERATOR] List all meters")
    public ResponseEntity<ApiResponse<PageResponse<MeterResponse>>> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(meterService.findAll(page, size, sortBy, sortDir)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    @Operation(summary = "[ADMIN, OPERATOR] Get meter by ID")
    public ResponseEntity<ApiResponse<MeterResponse>> findById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(meterService.findById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    @Operation(summary = "[ADMIN, OPERATOR] Update meter")
    public ResponseEntity<ApiResponse<MeterResponse>> update(@PathVariable String id, @Valid @RequestBody MeterRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Meter updated", meterService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    @Operation(summary = "[ADMIN, OPERATOR] Delete meter")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        meterService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Meter deleted", null));
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    @Operation(summary = "[ADMIN, OPERATOR] Search meters by number")
    public ResponseEntity<ApiResponse<PageResponse<MeterResponse>>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(meterService.search(q, page, size, sortBy, sortDir)));
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    @Operation(summary = "[ADMIN, OPERATOR] Activate meter")
    public ResponseEntity<ApiResponse<MeterResponse>> activate(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success("Meter activated", meterService.activate(id)));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    @Operation(summary = "[ADMIN, OPERATOR] Deactivate meter")
    public ResponseEntity<ApiResponse<MeterResponse>> deactivate(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success("Meter deactivated", meterService.deactivate(id)));
    }
}
