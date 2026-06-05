package com.utility.billing.controller;

import com.utility.billing.dto.response.ApiResponse;
import com.utility.billing.dto.response.NotificationResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.service.NotificationService;
import com.utility.billing.util.AppConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for customer notification retrieval and management.
 */
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "CUSTOMER (own only) + ADMIN (all)")
@SecurityRequirement(name = "Bearer Authentication")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    @Operation(
            summary = "[ADMIN, CUSTOMER] List notifications",
            description = "**Who can perform:** ADMIN, CUSTOMER\n\nCUSTOMER: own notifications only. ADMIN: all system notifications."
    )
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "sentAt") String sortBy,
            @RequestParam(defaultValue = AppConstants.SORT_DESC) String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.findForCurrentUser(page, size, sortBy, sortDir)));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    @Operation(
            summary = "[ADMIN, CUSTOMER] Mark notification as read",
            description = "**Who can perform:** ADMIN, CUSTOMER\n\nCUSTOMER can only mark **own** notifications as read."
    )
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success("Notification marked as read", notificationService.markAsRead(id)));
    }

    @GetMapping("/unread-count")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    @Operation(
            summary = "[ADMIN, CUSTOMER] Unread notification count",
            description = "**Who can perform:** ADMIN, CUSTOMER\n\nCUSTOMER: own unread count. ADMIN: all unread in system."
    )
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount() {
        long count = notificationService.getUnreadCount();
        return ResponseEntity.ok(ApiResponse.success(Map.of("unreadCount", count)));
    }
}
