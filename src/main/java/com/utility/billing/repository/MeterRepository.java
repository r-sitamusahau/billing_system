package com.utility.billing.repository;

import com.utility.billing.entity.Meter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * JPA repository for Meter entity persistence and queries.
 */
@Repository
public interface MeterRepository extends JpaRepository<Meter, String> {

    boolean existsByMeterNumber(String meterNumber);

    Optional<Meter> findByMeterNumber(String meterNumber);

    List<Meter> findByCustomerId(String customerId);

    Page<Meter> findByCustomerId(String customerId, Pageable pageable);

    @Query("SELECT m FROM Meter m WHERE LOWER(m.meterNumber) LIKE LOWER(CONCAT('%', :q, '%'))")
    Page<Meter> searchByMeterNumber(@Param("q") String query, Pageable pageable);
}
