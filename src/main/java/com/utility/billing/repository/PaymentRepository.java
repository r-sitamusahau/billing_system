package com.utility.billing.repository;

import com.utility.billing.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * JPA repository for Payment entity persistence.
 */
@Repository
public interface PaymentRepository extends JpaRepository<Payment, String> {

    List<Payment> findByBillIdOrderByPaymentDateDesc(String billId);

    Page<Payment> findByBillId(String billId, Pageable pageable);

    Page<Payment> findByCustomerId(String customerId, Pageable pageable);
}
