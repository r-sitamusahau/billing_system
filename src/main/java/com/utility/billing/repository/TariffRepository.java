package com.utility.billing.repository;

import com.utility.billing.entity.Tariff;
import com.utility.billing.enums.MeterType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * JPA repository for Tariff entity persistence and versioned tariff lookups.
 */
@Repository
public interface TariffRepository extends JpaRepository<Tariff, String> {

    @Query("SELECT t FROM Tariff t LEFT JOIN FETCH t.tiers WHERE t.meterType = :meterType " +
           "AND t.isActive = true AND t.effectiveFrom <= :date " +
           "AND (t.effectiveTo IS NULL OR t.effectiveTo >= :date) ORDER BY t.version DESC")
    Optional<Tariff> findActiveTariffForDate(@Param("meterType") MeterType meterType, @Param("date") LocalDate date);

    List<Tariff> findByMeterTypeAndIsActiveTrue(MeterType meterType);

    @Query("SELECT COALESCE(MAX(t.version), 0) FROM Tariff t WHERE t.meterType = :meterType")
    Integer findMaxVersionByMeterType(@Param("meterType") MeterType meterType);
}
