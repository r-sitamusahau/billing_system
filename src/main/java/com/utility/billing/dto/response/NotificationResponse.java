package com.utility.billing.dto.response;

import com.utility.billing.enums.NotificationType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Response DTO for customer notification messages.
 */
@Data
public class NotificationResponse {

    private String id;
    private String customerId;
    private String message;
    private NotificationType type;
    private Boolean isRead;
    private LocalDateTime sentAt;
}
