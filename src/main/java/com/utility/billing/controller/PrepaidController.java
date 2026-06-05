package com.utility.billing.controller;

import com.utility.billing.dto.request.PrepaidTopUpRequest;
import com.utility.billing.dto.response.ApiResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.dto.response.PrepaidBalanceResponse;
import com.utility.billing.dto.response.PrepaidTransactionResponse;
import com.utility.billing.service.PrepaidService;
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
 * REST controller for prepaid billing — top-ups and balance management.
 */
@RestController
@RequestMapping("/api/v1/prepaid")
@RequiredArgsConstructor
@Tag(name = "Prepaid Billing", description = "PREPAID meters — top-up, balance, transactions")
@SecurityRequirement(name = "Bearer Authentication")
public class PrepaidController {

    private final PrepaidService prepaidService;

    @PostMapping("/topup")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE')")
    @Operation(
            summary = "[ADMIN, FINANCE] Top up prepaid meter balance",
            description = "**Who can perform:** ADMIN, FINANCE\n\nAdds credit to a PREPAID meter. Consumption is auto-deducted on readings."
    )
    public ResponseEntity<ApiResponse<PrepaidTransactionResponse>> topUp(@Valid @RequestBody PrepaidTopUpRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Prepaid top-up successful", prepaidService.topUp(request)));
    }

    @GetMapping("/balance/{meterId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'OPERATOR', 'CUSTOMER')")
    @Operation(
            summary = "[ADMIN, FINANCE, OPERATOR, CUSTOMER] Get prepaid meter balance",
            description = "**Who can perform:** ADMIN, FINANCE, OPERATOR, CUSTOMER\n\nAll authenticated roles can check balance for a PREPAID meter."
    )
    public ResponseEntity<ApiResponse<PrepaidBalanceResponse>> getBalance(@PathVariable String meterId) {
        return ResponseEntity.ok(ApiResponse.success(prepaidService.getBalance(meterId)));
    }

    @GetMapping("/my-transactions")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(
            summary = "[CUSTOMER] My prepaid transactions",
            description = "**Who can perform:** CUSTOMER\n\nTop-ups and consumption deductions for the logged-in customer."
    )
    public ResponseEntity<ApiResponse<PageResponse<PrepaidTransactionResponse>>> getMyTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(prepaidService.getMyTransactions(page, size, sortBy, sortDir)));
    }

    @GetMapping("/meter/{meterId}/transactions")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'OPERATOR', 'CUSTOMER')")
    @Operation(
            summary = "[ADMIN, FINANCE, OPERATOR, CUSTOMER] Prepaid transactions by meter",
            description = "**Who can perform:** ADMIN, FINANCE, OPERATOR, CUSTOMER\n\nTransaction history for a specific PREPAID meter."
    )
    public ResponseEntity<ApiResponse<PageResponse<PrepaidTransactionResponse>>> getMeterTransactions(
            @PathVariable String meterId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(prepaidService.getTransactionsByMeter(meterId, page, size, sortBy, sortDir)));
    }
}
