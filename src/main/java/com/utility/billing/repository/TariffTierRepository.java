package com.utility.billing.repository;

import com.utility.billing.entity.TariffTier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * JPA repository for TariffTier entity persistence.
 */
@Repository
public interface TariffTierRepository extends JpaRepository<TariffTier, String> {

    List<TariffTier> findByTariffIdOrderByMinUnitsAsc(String tariffId);
}
