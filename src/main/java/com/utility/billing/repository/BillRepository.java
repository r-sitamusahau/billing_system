package com.utility.billing.repository;

import com.utility.billing.entity.Bill;
import com.utility.billing.enums.BillStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * JPA repository for Bill entity persistence and filtered queries.
 */
@Repository
public interface BillRepository extends JpaRepository<Bill, String> {

    Optional<Bill> findByBillNumber(String billNumber);

    boolean existsByMeterReadingId(String meterReadingId);

    Page<Bill> findByCustomerId(String customerId, Pageable pageable);

    @Query("SELECT b FROM Bill b WHERE (:status IS NULL OR b.status = :status) " +
           "AND (:month IS NULL OR b.billingMonth = :month) " +
           "AND (:year IS NULL OR b.billingYear = :year)")
    Page<Bill> findWithFilters(@Param("status") BillStatus status,
                               @Param("month") Integer month,
                               @Param("year") Integer year,
                               Pageable pageable);

    @Query("SELECT b FROM Bill b WHERE b.customer.id = :customerId " +
           "AND (:status IS NULL OR b.status = :status) " +
           "AND (:month IS NULL OR b.billingMonth = :month) " +
           "AND (:year IS NULL OR b.billingYear = :year)")
    Page<Bill> findWithFiltersForCustomer(@Param("customerId") String customerId,
                                          @Param("status") BillStatus status,
                                          @Param("month") Integer month,
                                          @Param("year") Integer year,
                                          Pageable pageable);

    @Query("SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM Bill b " +
           "WHERE b.meter.id = :meterId AND b.outstandingBalance > 0 " +
           "AND (b.billingYear < :year OR (b.billingYear = :year AND b.billingMonth < :month))")
    boolean existsPriorUnpaidBill(@Param("meterId") String meterId,
                                  @Param("year") Integer year,
                                  @Param("month") Integer month);
}
