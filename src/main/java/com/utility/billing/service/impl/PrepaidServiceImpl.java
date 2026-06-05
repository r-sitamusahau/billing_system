package com.utility.billing.service.impl;

import com.utility.billing.dto.request.PrepaidTopUpRequest;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.dto.response.PrepaidBalanceResponse;
import com.utility.billing.dto.response.PrepaidTransactionResponse;
import com.utility.billing.entity.Customer;
import com.utility.billing.entity.Meter;
import com.utility.billing.entity.PrepaidTransaction;
import com.utility.billing.entity.User;
import com.utility.billing.enums.BillingModel;
import com.utility.billing.enums.PrepaidTransactionType;
import com.utility.billing.exception.BusinessRuleViolationException;
import com.utility.billing.exception.ResourceNotFoundException;
import com.utility.billing.mapper.PrepaidMapper;
import com.utility.billing.repository.MeterRepository;
import com.utility.billing.repository.PrepaidTransactionRepository;
import com.utility.billing.service.PrepaidService;
import com.utility.billing.util.AppConstants;
import com.utility.billing.util.PaginationUtil;
import com.utility.billing.util.SecurityUtils;
import com.utility.billing.util.SimpleIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Prepaid billing service for electricity/water prepaid meters.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PrepaidServiceImpl implements PrepaidService {

    private final MeterRepository meterRepository;
    private final PrepaidTransactionRepository prepaidTransactionRepository;
    private final PrepaidMapper prepaidMapper;
    private final SecurityUtils securityUtils;
    private final SimpleIdGenerator idGenerator;

    @Override
    @Transactional
    public PrepaidTransactionResponse topUp(PrepaidTopUpRequest request) {
        log.info("Prepaid top-up for meter: {}", request.getMeterId());
        Meter meter = getPrepaidMeter(request.getMeterId());
        User processor = securityUtils.getCurrentUser();

        BigDecimal newBalance = meter.getPrepaidBalance().add(request.getAmount());
        meter.setPrepaidBalance(newBalance);
        meterRepository.save(meter);

        String reference = "PREPAID-" + System.currentTimeMillis();
        PrepaidTransaction transaction = PrepaidTransaction.builder()
                .id(idGenerator.nextPrepaidTxId())
                .meter(meter)
                .customer(meter.getCustomer())
                .transactionType(PrepaidTransactionType.TOP_UP)
                .amount(request.getAmount())
                .balanceAfter(newBalance)
                .reference(reference)
                .processedBy(processor)
                .build();

        log.info("Prepaid top-up completed. New balance: {}", newBalance);
        return prepaidMapper.toTransactionResponse(prepaidTransactionRepository.save(transaction));
    }

    @Override
    @Transactional(readOnly = true)
    public PrepaidBalanceResponse getBalance(String meterId) {
        log.info("Getting prepaid balance for meter: {}", meterId);
        Meter meter = getPrepaidMeter(meterId);
        if (securityUtils.isCustomer()) {
            securityUtils.verifyCustomerOwnership(meter.getCustomer().getId());
        }
        return prepaidMapper.toBalanceResponse(meter);
    }

    @Override
    public PageResponse<PrepaidTransactionResponse> getMyTransactions(int page, int size, String sortBy, String sortDir) {
        log.info("Listing prepaid transactions for current customer");
        Customer customer = securityUtils.getCurrentCustomer();
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(
                prepaidTransactionRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId(), pageable)
                        .map(prepaidMapper::toTransactionResponse));
    }

    @Override
    public PageResponse<PrepaidTransactionResponse> getTransactionsByMeter(String meterId, int page, int size, String sortBy, String sortDir) {
        log.info("Listing prepaid transactions for meter: {}", meterId);
        Meter meter = getPrepaidMeter(meterId);
        if (securityUtils.isCustomer()) {
            securityUtils.verifyCustomerOwnership(meter.getCustomer().getId());
        }
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(
                prepaidTransactionRepository.findByMeterIdOrderByCreatedAtDesc(meterId, pageable)
                        .map(prepaidMapper::toTransactionResponse));
    }

    private Meter getPrepaidMeter(String meterId) {
        Meter meter = meterRepository.findById(meterId)
                .orElseThrow(() -> new ResourceNotFoundException("Meter not found: " + meterId));
        if (meter.getBillingModel() != BillingModel.PREPAID) {
            throw new BusinessRuleViolationException("Meter is not on a prepaid billing model: " + meter.getMeterNumber());
        }
        return meter;
    }
}
