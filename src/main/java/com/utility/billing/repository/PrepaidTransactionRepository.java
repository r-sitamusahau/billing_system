package com.utility.billing.repository;

import com.utility.billing.entity.PrepaidTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


/**
 * JPA repository for prepaid transaction records.
 */
@Repository
public interface PrepaidTransactionRepository extends JpaRepository<PrepaidTransaction, String> {

    Page<PrepaidTransaction> findByCustomerIdOrderByCreatedAtDesc(String customerId, Pageable pageable);

    Page<PrepaidTransaction> findByMeterIdOrderByCreatedAtDesc(String meterId, Pageable pageable);
}
