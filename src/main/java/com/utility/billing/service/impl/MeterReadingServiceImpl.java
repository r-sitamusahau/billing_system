package com.utility.billing.service.impl;

import com.utility.billing.dto.request.MeterReadingRequest;
import com.utility.billing.dto.response.MeterReadingResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.entity.*;
import com.utility.billing.enums.BillingModel;
import com.utility.billing.enums.MeterStatus;
import com.utility.billing.enums.PrepaidTransactionType;
import com.utility.billing.exception.BusinessRuleViolationException;
import com.utility.billing.exception.ResourceNotFoundException;
import com.utility.billing.mapper.MeterReadingMapper;
import com.utility.billing.repository.MeterReadingRepository;
import com.utility.billing.repository.MeterRepository;
import com.utility.billing.repository.PrepaidTransactionRepository;
import com.utility.billing.repository.TariffRepository;
import com.utility.billing.security.CustomUserDetailsService;
import com.utility.billing.service.MeterReadingService;
import com.utility.billing.util.BillingCalculator;
import com.utility.billing.util.PaginationUtil;
import com.utility.billing.util.SimpleIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Meter reading service enforcing business rules for consumption capture.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MeterReadingServiceImpl implements MeterReadingService {

    private final MeterReadingRepository meterReadingRepository;
    private final MeterRepository meterRepository;
    private final MeterReadingMapper meterReadingMapper;
    private final CustomUserDetailsService userDetailsService;
    private final TariffRepository tariffRepository;
    private final PrepaidTransactionRepository prepaidTransactionRepository;
    private final SimpleIdGenerator idGenerator;

    @Override
    @Transactional
    public MeterReadingResponse create(MeterReadingRequest request) {
        log.info("Capturing meter reading for meter: {}", request.getMeterId());

        Meter meter = meterRepository.findById(request.getMeterId())
                .orElseThrow(() -> new ResourceNotFoundException("Meter not found"));

        // Business rule: meter must be ACTIVE
        if (meter.getStatus() != MeterStatus.ACTIVE) {
            throw new BusinessRuleViolationException("Cannot capture reading for inactive meter: " + meter.getMeterNumber());
        }

        validateReadingDate(meter, request.getReadingDate());

        // Business rule: current reading must be strictly greater than previous
        if (request.getCurrentReading().compareTo(request.getPreviousReading()) <= 0) {
            throw new BusinessRuleViolationException(
                    "Current reading (" + request.getCurrentReading() + ") must be greater than previous reading (" + request.getPreviousReading() + ")");
        }

        int month = request.getReadingDate().getMonthValue();
        int year = request.getReadingDate().getYear();

        // Business rule: only one reading per meter per month/year
        if (meterReadingRepository.existsByMeterIdAndReadingMonthAndReadingYear(meter.getId(), month, year)) {
            throw new BusinessRuleViolationException(
                    "A reading already exists for meter " + meter.getMeterNumber() + " in " + month + "/" + year);
        }

        BigDecimal consumption = request.getCurrentReading().subtract(request.getPreviousReading());
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User capturedBy = userDetailsService.loadUserEntityByEmail(email);

        MeterReading reading = MeterReading.builder()
                .id(idGenerator.nextReadingId())
                .meter(meter)
                .previousReading(request.getPreviousReading())
                .currentReading(request.getCurrentReading())
                .consumption(consumption)
                .readingDate(request.getReadingDate())
                .readingMonth(month)
                .readingYear(year)
                .capturedBy(capturedBy)
                .build();

        MeterReading saved = meterReadingRepository.save(reading);

        // Prepaid meters: deduct consumption cost from prepaid balance immediately
        if (meter.getBillingModel() == BillingModel.PREPAID) {
            deductPrepaidBalance(meter, saved, capturedBy);
        }

        log.info("Meter reading captured: {}", saved.getId());
        return meterReadingMapper.toResponse(saved);
    }

    @Override
    public PageResponse<MeterReadingResponse> findAll(int page, int size, String sortBy, String sortDir) {
        log.info("Listing meter readings");
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(meterReadingRepository.findAll(pageable).map(meterReadingMapper::toResponse));
    }

    @Override
    public MeterReadingResponse findById(String id) {
        log.info("Finding meter reading: {}", id);
        return meterReadingMapper.toResponse(getReading(id));
    }

    @Override
    public PageResponse<MeterReadingResponse> findByMeter(String meterId, int page, int size, String sortBy, String sortDir) {
        log.info("Finding readings for meter: {}", meterId);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(meterReadingRepository.findByMeterId(meterId, pageable).map(meterReadingMapper::toResponse));
    }

    @Override
    @Transactional
    public MeterReadingResponse update(String id, MeterReadingRequest request) {
        log.info("Updating meter reading: {}", id);
        MeterReading reading = getReading(id);
        Meter meter = reading.getMeter();
        validateReadingDate(meter, request.getReadingDate());
        validateReadings(request.getPreviousReading(), request.getCurrentReading());

        int month = request.getReadingDate().getMonthValue();
        int year = request.getReadingDate().getYear();
        if (meterReadingRepository.existsByMeterIdAndReadingMonthAndReadingYearAndIdNot(
                meter.getId(), month, year, id)) {
            throw new BusinessRuleViolationException(
                    "A reading already exists for meter " + meter.getMeterNumber() + " in " + month + "/" + year);
        }

        reading.setPreviousReading(request.getPreviousReading());
        reading.setCurrentReading(request.getCurrentReading());
        reading.setConsumption(request.getCurrentReading().subtract(request.getPreviousReading()));
        reading.setReadingDate(request.getReadingDate());
        reading.setReadingMonth(request.getReadingDate().getMonthValue());
        reading.setReadingYear(request.getReadingDate().getYear());

        return meterReadingMapper.toResponse(meterReadingRepository.save(reading));
    }

    @Override
    @Transactional
    public void delete(String id) {
        log.info("Deleting meter reading: {}", id);
        meterReadingRepository.delete(getReading(id));
    }

    private void validateReadings(BigDecimal previous, BigDecimal current) {
        if (current.compareTo(previous) <= 0) {
            throw new BusinessRuleViolationException("Current reading must be greater than previous reading");
        }
    }

    private void validateReadingDate(Meter meter, LocalDate readingDate) {
        if (readingDate.isBefore(meter.getInstallationDate())) {
            throw new BusinessRuleViolationException(
                    "Reading date (" + readingDate + ") cannot be before meter installation date ("
                            + meter.getInstallationDate() + ")");
        }
    }

    private void deductPrepaidBalance(Meter meter, MeterReading reading, User capturedBy) {
        Tariff tariff = tariffRepository.findActiveTariffForDate(meter.getMeterType(), reading.getReadingDate())
                .orElseThrow(() -> new BusinessRuleViolationException(
                        "No active tariff found for prepaid meter: " + meter.getMeterNumber()));

        BigDecimal charge = BillingCalculator.calculateTotalAmount(tariff, reading.getConsumption());
        if (meter.getPrepaidBalance().compareTo(charge) < 0) {
            throw new BusinessRuleViolationException(
                    "Insufficient prepaid balance. Required: " + charge + " FRW, Available: " + meter.getPrepaidBalance() + " FRW");
        }

        BigDecimal newBalance = meter.getPrepaidBalance().subtract(charge);
        meter.setPrepaidBalance(newBalance);
        meterRepository.save(meter);

        PrepaidTransaction transaction = PrepaidTransaction.builder()
                .id(idGenerator.nextPrepaidTxId())
                .meter(meter)
                .customer(meter.getCustomer())
                .transactionType(PrepaidTransactionType.CONSUMPTION_DEDUCTION)
                .amount(charge)
                .balanceAfter(newBalance)
                .reference("DEDUCT-" + System.currentTimeMillis())
                .processedBy(capturedBy)
                .build();
        prepaidTransactionRepository.save(transaction);
        log.info("Prepaid deduction of {} FRW for meter {}. New balance: {}", charge, meter.getMeterNumber(), newBalance);
    }

    private MeterReading getReading(String id) {
        return meterReadingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meter reading not found: " + id));
    }
}
