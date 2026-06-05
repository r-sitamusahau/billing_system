package com.utility.billing.repository;

import com.utility.billing.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


/**
 * JPA repository for Notification entity persistence.
 */
@Repository
public interface NotificationRepository extends JpaRepository<Notification, String> {

    Page<Notification> findByCustomerIdOrderBySentAtDesc(String customerId, Pageable pageable);

    long countByCustomerIdAndIsReadFalse(String customerId);

    Page<Notification> findAllByOrderBySentAtDesc(Pageable pageable);

    long countByIsReadFalse();
}
