package com.utility.billing.service.impl;

import com.utility.billing.dto.response.NotificationResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.entity.Customer;
import com.utility.billing.entity.Notification;
import com.utility.billing.exception.ResourceNotFoundException;
import com.utility.billing.exception.UnauthorizedException;
import com.utility.billing.mapper.NotificationMapper;
import com.utility.billing.repository.NotificationRepository;
import com.utility.billing.service.NotificationService;
import com.utility.billing.util.PaginationUtil;
import com.utility.billing.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Notification service — customers see own notifications, admins see all.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final SecurityUtils securityUtils;

    @Override
    public PageResponse<NotificationResponse> findForCurrentUser(int page, int size, String sortBy, String sortDir) {
        log.info("Listing notifications for current user");
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);

        // Admin sees all system notifications
        if (securityUtils.hasRole(com.utility.billing.enums.Role.ROLE_ADMIN)) {
            return PageResponse.from(
                    notificationRepository.findAllByOrderBySentAtDesc(pageable)
                            .map(notificationMapper::toResponse));
        }

        // Customer sees only their linked profile notifications
        Customer customer = securityUtils.getCurrentCustomer();
        return PageResponse.from(
                notificationRepository.findByCustomerIdOrderBySentAtDesc(customer.getId(), pageable)
                        .map(notificationMapper::toResponse));
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(String id) {
        log.info("Marking notification as read: {}", id);
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));

        // Customer may only mark their own notifications
        if (securityUtils.isCustomer()) {
            Customer customer = securityUtils.getCurrentCustomer();
            if (!notification.getCustomer().getId().equals(customer.getId())) {
                throw new UnauthorizedException("You can only mark your own notifications as read");
            }
        }

        notification.setIsRead(true);
        return notificationMapper.toResponse(notificationRepository.save(notification));
    }

    @Override
    public long getUnreadCount() {
        log.info("Getting unread notification count");

        if (securityUtils.hasRole(com.utility.billing.enums.Role.ROLE_ADMIN)) {
            return notificationRepository.countByIsReadFalse();
        }

        Customer customer = securityUtils.getCurrentCustomer();
        return notificationRepository.countByCustomerIdAndIsReadFalse(customer.getId());
    }
}
