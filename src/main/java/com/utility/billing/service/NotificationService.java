package com.utility.billing.service;

import com.utility.billing.dto.response.NotificationResponse;
import com.utility.billing.dto.response.PageResponse;


/**
 * Service interface for customer notification management.
 */
public interface NotificationService {

    PageResponse<NotificationResponse> findForCurrentUser(int page, int size, String sortBy, String sortDir);

    NotificationResponse markAsRead(String id);

    long getUnreadCount();
}
