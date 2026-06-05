package com.utility.billing.controller;

import com.utility.billing.dto.request.PaymentRequest;
import com.utility.billing.dto.response.ApiResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.dto.response.PaymentResponse;
import com.utility.billing.service.PaymentService;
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
 * REST controller for payment recording and history.
 */
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "ADMIN + FINANCE record payments; CUSTOMER views history")
@SecurityRequirement(name = "Bearer Authentication")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE')")
    @Operation(
            summary = "[ADMIN, FINANCE] Record payment against bill",
            description = "**Who can perform:** ADMIN, FINANCE\n\nPartial or full payment on APPROVED/OVERDUE bills. Full payment triggers mark_bill_paid + email."
    )
    public ResponseEntity<ApiResponse<PaymentResponse>> recordPayment(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Payment recorded", paymentService.recordPayment(request)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE')")
    @Operation(summary = "[ADMIN, FINANCE] List all payments")
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.findAll(page, size, sortBy, sortDir)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE')")
    @Operation(summary = "[ADMIN, FINANCE] Get payment by ID")
    public ResponseEntity<ApiResponse<PaymentResponse>> findById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.findById(id)));
    }

    @GetMapping("/bill/{billId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE')")
    @Operation(summary = "[ADMIN, FINANCE] Get payments for a bill")
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> findByBill(
            @PathVariable String billId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.findByBill(billId, page, size, sortBy, sortDir)));
    }

    @GetMapping("/my-history")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(
            summary = "[CUSTOMER] My payment history",
            description = "**Who can perform:** CUSTOMER\n\nReturns payments for the **logged-in customer's** linked profile only."
    )
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> findMyHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.findMyPaymentHistory(page, size, sortBy, sortDir)));
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'CUSTOMER')")
    @Operation(
            summary = "[ADMIN, FINANCE, CUSTOMER] Payment history by customer",
            description = "**Who can perform:** ADMIN, FINANCE, CUSTOMER\n\nCUSTOMER can only access **their own** customerId."
    )
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> findByCustomer(
            @PathVariable String customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.findByCustomer(customerId, page, size, sortBy, sortDir)));
    }
}
