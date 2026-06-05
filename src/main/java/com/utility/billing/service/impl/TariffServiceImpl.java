package com.utility.billing.service.impl;

import com.utility.billing.dto.request.TariffRequest;
import com.utility.billing.dto.request.TariffTierRequest;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.dto.response.TariffResponse;
import com.utility.billing.dto.response.TariffTierResponse;
import com.utility.billing.entity.Tariff;
import com.utility.billing.entity.TariffTier;
import com.utility.billing.enums.TariffType;
import com.utility.billing.exception.BusinessRuleViolationException;
import com.utility.billing.exception.ResourceNotFoundException;
import com.utility.billing.mapper.TariffMapper;
import com.utility.billing.repository.TariffRepository;
import com.utility.billing.repository.TariffTierRepository;
import com.utility.billing.service.TariffService;
import com.utility.billing.util.PaginationUtil;
import com.utility.billing.util.SimpleIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Tariff service with versioning — new tariffs apply only to future billing cycles.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TariffServiceImpl implements TariffService {

    private final TariffRepository tariffRepository;
    private final TariffTierRepository tariffTierRepository;
    private final TariffMapper tariffMapper;
    private final SimpleIdGenerator idGenerator;

    @Override
    @Transactional
    public TariffResponse create(TariffRequest request) {
        log.info("Creating tariff: {}", request.getName());

        // Assign next version number for the meter type
        Integer maxVersion = tariffRepository.findMaxVersionByMeterType(request.getMeterType());
        Tariff tariff = tariffMapper.toEntity(request);
        tariff.setId(idGenerator.nextTariffId());
        tariff.setVersion(maxVersion + 1);

        Tariff saved = tariffRepository.save(tariff);
        log.info("Tariff created with version {}: {}", saved.getVersion(), saved.getId());
        return tariffMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TariffResponse> findAll(int page, int size, String sortBy, String sortDir) {
        log.info("Listing tariffs");
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(tariffRepository.findAll(pageable).map(tariffMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public TariffResponse findById(String id) {
        log.info("Finding tariff: {}", id);
        return tariffMapper.toResponse(getTariff(id));
    }

    @Override
    @Transactional
    public TariffResponse update(String id, TariffRequest request) {
        log.info("Publishing new tariff version to replace: {}", id);
        Tariff existing = getTariff(id);

        // Exam rule: rate changes must be versioned and apply only to future billing cycles
        if (!request.getEffectiveFrom().isAfter(LocalDate.now())) {
            throw new BusinessRuleViolationException(
                    "effectiveFrom must be a future date so the new tariff applies only to future billing cycles");
        }

        if (request.getMeterType() != existing.getMeterType()) {
            throw new BusinessRuleViolationException(
                    "Cannot change meter type when versioning a tariff — create a new tariff instead");
        }

        // Retire the current tariff up to the day before the new version takes effect
        existing.setIsActive(false);
        existing.setEffectiveTo(request.getEffectiveFrom().minusDays(1));
        tariffRepository.save(existing);

        Integer maxVersion = tariffRepository.findMaxVersionByMeterType(request.getMeterType());
        Tariff newVersion = tariffMapper.toEntity(request);
        newVersion.setId(idGenerator.nextTariffId());
        newVersion.setVersion(maxVersion + 1);
        newVersion.setIsActive(true);
        newVersion.setEffectiveTo(request.getEffectiveTo());
        Tariff saved = tariffRepository.save(newVersion);

        // Carry tier definitions forward for tiered tariffs
        if (existing.getTariffType() == TariffType.TIERED) {
            copyTiers(existing, saved);
        }

        log.info("Tariff version {} created (replaces {}). Effective from {}", saved.getVersion(), id, saved.getEffectiveFrom());
        return tariffMapper.toResponse(saved);
    }

    private void copyTiers(Tariff source, Tariff target) {
        for (TariffTier tier : tariffTierRepository.findByTariffIdOrderByMinUnitsAsc(source.getId())) {
            TariffTier copied = TariffTier.builder()
                    .id(idGenerator.nextTierId())
                    .tariff(target)
                    .minUnits(tier.getMinUnits())
                    .maxUnits(tier.getMaxUnits())
                    .pricePerUnit(tier.getPricePerUnit())
                    .build();
            tariffTierRepository.save(copied);
        }
    }

    @Override
    @Transactional
    public void delete(String id) {
        log.info("Deleting tariff: {}", id);
        Tariff tariff = getTariff(id);
        tariff.setIsActive(false);
        tariffRepository.save(tariff);
    }

    @Override
    @Transactional
    public TariffTierResponse addTier(String tariffId, TariffTierRequest request) {
        log.info("Adding tier to tariff: {}", tariffId);
        Tariff tariff = getTariff(tariffId);
        TariffTier tier = TariffTier.builder()
                .id(idGenerator.nextTierId())
                .tariff(tariff)
                .minUnits(request.getMinUnits())
                .maxUnits(request.getMaxUnits())
                .pricePerUnit(request.getPricePerUnit())
                .build();
        return tariffMapper.toTierResponse(tariffTierRepository.save(tier));
    }

    @Override
    public List<TariffTierResponse> getTiers(String tariffId) {
        log.info("Getting tiers for tariff: {}", tariffId);
        getTariff(tariffId);
        return tariffTierRepository.findByTariffIdOrderByMinUnitsAsc(tariffId).stream()
                .map(tariffMapper::toTierResponse)
                .toList();
    }

    @Override
    @Transactional
    public void deleteTier(String tierId) {
        log.info("Deleting tier: {}", tierId);
        TariffTier tier = tariffTierRepository.findById(tierId)
                .orElseThrow(() -> new ResourceNotFoundException("Tariff tier not found: " + tierId));
        tariffTierRepository.delete(tier);
    }

    private Tariff getTariff(String id) {
        return tariffRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tariff not found: " + id));
    }
}
