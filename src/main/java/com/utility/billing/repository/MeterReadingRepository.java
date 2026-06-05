package com.utility.billing.repository;

import com.utility.billing.entity.MeterReading;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * JPA repository for MeterReading entity persistence and queries.
 */
@Repository
public interface MeterReadingRepository extends JpaRepository<MeterReading, String> {

    boolean existsByMeterIdAndReadingMonthAndReadingYear(String meterId, Integer month, Integer year);

    boolean existsByMeterIdAndReadingMonthAndReadingYearAndIdNot(
            String meterId, Integer month, Integer year, String id);

    Optional<MeterReading> findByMeterIdAndReadingMonthAndReadingYear(String meterId, Integer month, Integer year);

    List<MeterReading> findByMeterIdOrderByReadingDateDesc(String meterId);

    Page<MeterReading> findByMeterId(String meterId, Pageable pageable);
}
