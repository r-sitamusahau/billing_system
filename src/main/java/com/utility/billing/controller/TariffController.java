package com.utility.billing.controller;

import com.utility.billing.dto.request.TariffRequest;
import com.utility.billing.dto.request.TariffTierRequest;
import com.utility.billing.dto.response.*;
import com.utility.billing.service.TariffService;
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

import java.util.List;

/**
 * REST controller for tariff and tier configuration (Admin only).
 */
@RestController
@RequestMapping("/api/v1/tariffs")
@RequiredArgsConstructor
@Tag(name = "Tariffs", description = "ADMIN only — configure flat/tiered rates, VAT, penalties")
@SecurityRequirement(name = "Bearer Authentication")
public class TariffController {

    private final TariffService tariffService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "[ADMIN] Create new tariff version")
    public ResponseEntity<ApiResponse<TariffResponse>> create(@Valid @RequestBody TariffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tariff created", tariffService.create(request)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "[ADMIN] List all tariffs")
    public ResponseEntity<ApiResponse<PageResponse<TariffResponse>>> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(tariffService.findAll(page, size, sortBy, sortDir)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "[ADMIN] Get tariff by ID")
    public ResponseEntity<ApiResponse<TariffResponse>> findById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(tariffService.findById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "[ADMIN] Publish new tariff version",
            description = "**Who can perform:** ADMIN\n\nRetires old tariff. Requires **future** effectiveFrom — applies only to future billing cycles."
    )
    public ResponseEntity<ApiResponse<TariffResponse>> update(@PathVariable String id, @Valid @RequestBody TariffRequest request) {
        return ResponseEntity.ok(ApiResponse.success("New tariff version published", tariffService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "[ADMIN] Deactivate tariff")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        tariffService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Tariff deactivated", null));
    }

    @PostMapping("/{id}/tiers")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "[ADMIN] Add tier to tariff")
    public ResponseEntity<ApiResponse<TariffTierResponse>> addTier(@PathVariable String id, @Valid @RequestBody TariffTierRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tier added", tariffService.addTier(id, request)));
    }

    @GetMapping("/{id}/tiers")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "[ADMIN] Get tariff tiers")
    public ResponseEntity<ApiResponse<List<TariffTierResponse>>> getTiers(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(tariffService.getTiers(id)));
    }

    @DeleteMapping("/tiers/{tierId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "[ADMIN] Delete tariff tier")
    public ResponseEntity<ApiResponse<Void>> deleteTier(@PathVariable String tierId) {
        tariffService.deleteTier(tierId);
        return ResponseEntity.ok(ApiResponse.success("Tier deleted", null));
    }
}
