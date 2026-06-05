package com.utility.billing.controller;

import com.utility.billing.dto.request.BillGenerateRequest;
import com.utility.billing.dto.response.ApiResponse;
import com.utility.billing.dto.response.BillResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.enums.BillStatus;
import com.utility.billing.service.BillService;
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
 * REST controller for bill generation, approval, and management.
 */
@RestController
@RequestMapping("/api/v1/bills")
@RequiredArgsConstructor
@Tag(name = "Bills", description = "Postpaid bill lifecycle — generate, approve, pay, overdue")
@SecurityRequirement(name = "Bearer Authentication")
public class BillController {

    private final BillService billService;

    @PostMapping("/generate")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE')")
    @Operation(
            summary = "[ADMIN, FINANCE] Generate bill from meter reading",
            description = "**Who can perform:** ADMIN, FINANCE\n\nCreates PENDING postpaid bill. DB trigger inserts notification + email sent to customer."
    )
    public ResponseEntity<ApiResponse<BillResponse>> generate(@Valid @RequestBody BillGenerateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Bill generated", billService.generateBill(request)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'CUSTOMER')")
    @Operation(
            summary = "[ADMIN, FINANCE, CUSTOMER] List bills with filters",
            description = "**Who can perform:** ADMIN, FINANCE, CUSTOMER\n\nCUSTOMER sees **own bills only**. ADMIN/FINANCE see all."
    )
    public ResponseEntity<ApiResponse<PageResponse<BillResponse>>> findAll(
            @RequestParam(required = false) BillStatus status,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(billService.findAll(status, month, year, page, size, sortBy, sortDir)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'CUSTOMER')")
    @Operation(
            summary = "[ADMIN, FINANCE, CUSTOMER] Get bill by ID",
            description = "**Who can perform:** ADMIN, FINANCE, CUSTOMER\n\nCUSTOMER can only view **own** bills."
    )
    public ResponseEntity<ApiResponse<BillResponse>> findById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(billService.findById(id)));
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE', 'CUSTOMER')")
    @Operation(
            summary = "[ADMIN, FINANCE, CUSTOMER] Get bills by customer ID",
            description = "**Who can perform:** ADMIN, FINANCE, CUSTOMER\n\nCUSTOMER can only query **their own** customerId."
    )
    public ResponseEntity<ApiResponse<PageResponse<BillResponse>>> findByCustomer(
            @PathVariable String customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(billService.findByCustomer(customerId, page, size, sortBy, sortDir)));
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'FINANCE')")
    @Operation(
            summary = "[ADMIN, FINANCE] Approve pending bill",
            description = "**Who can perform:** ADMIN, FINANCE\n\nChanges status PENDING → APPROVED. Customer can then pay."
    )
    public ResponseEntity<ApiResponse<BillResponse>> approve(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success("Bill approved", billService.approve(id)));
    }

    @PatchMapping("/{id}/mark-overdue")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "[ADMIN] Mark bill overdue",
            description = "**Who can perform:** ADMIN\n\nAPPROVED bill past due date → OVERDUE + late penalty + email reminder."
    )
    public ResponseEntity<ApiResponse<BillResponse>> markOverdue(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success("Bill marked overdue", billService.markOverdue(id)));
    }

    @PostMapping("/process-overdue")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "[ADMIN] Process all overdue bills (stored procedure)",
            description = "**Who can perform:** ADMIN\n\nRuns cursor procedure to mark overdue bills and insert notifications."
    )
    public ResponseEntity<ApiResponse<Void>> processOverdue() {
        billService.processOverdueBills();
        return ResponseEntity.ok(ApiResponse.success("Overdue bills processed", null));
    }
}
