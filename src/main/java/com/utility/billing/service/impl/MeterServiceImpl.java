package com.utility.billing.service.impl;

import com.utility.billing.dto.request.MeterRequest;
import com.utility.billing.dto.response.MeterResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.entity.Customer;
import com.utility.billing.entity.Meter;
import com.utility.billing.enums.BillingModel;
import com.utility.billing.enums.MeterStatus;
import com.utility.billing.exception.DuplicateResourceException;
import com.utility.billing.exception.ResourceNotFoundException;
import com.utility.billing.mapper.MeterMapper;
import com.utility.billing.repository.CustomerRepository;
import com.utility.billing.repository.MeterRepository;
import com.utility.billing.service.MeterService;
import com.utility.billing.util.PaginationUtil;
import com.utility.billing.util.SimpleIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Meter management service for utility meter CRUD and activation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MeterServiceImpl implements MeterService {

    private final MeterRepository meterRepository;
    private final CustomerRepository customerRepository;
    private final MeterMapper meterMapper;
    private final SimpleIdGenerator idGenerator;

    @Override
    @Transactional
    public MeterResponse create(MeterRequest request) {
        log.info("Creating meter: {}", request.getMeterNumber());
        if (meterRepository.existsByMeterNumber(request.getMeterNumber())) {
            throw new DuplicateResourceException("Meter number already exists: " + request.getMeterNumber());
        }
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        validateInstallationDate(request.getInstallationDate());
        Meter meter = meterMapper.toEntity(request);
        meter.setId(idGenerator.nextMeterId());
        meter.setCustomer(customer);
        meter.setBillingModel(request.getBillingModel() != null ? request.getBillingModel() : BillingModel.POSTPAID);
        meter.setPrepaidBalance(BigDecimal.ZERO);
        return meterMapper.toResponse(meterRepository.save(meter));
    }

    @Override
    public PageResponse<MeterResponse> findAll(int page, int size, String sortBy, String sortDir) {
        log.info("Listing meters");
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(meterRepository.findAll(pageable).map(meterMapper::toResponse));
    }

    @Override
    public MeterResponse findById(String id) {
        log.info("Finding meter: {}", id);
        return meterMapper.toResponse(getMeter(id));
    }

    @Override
    @Transactional
    public MeterResponse update(String id, MeterRequest request) {
        log.info("Updating meter: {}", id);
        Meter meter = getMeter(id);
        validateInstallationDate(request.getInstallationDate());
        meterMapper.updateEntity(request, meter);
        if (request.getCustomerId() != null) {
            Customer customer = customerRepository.findById(request.getCustomerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
            meter.setCustomer(customer);
        }
        return meterMapper.toResponse(meterRepository.save(meter));
    }

    @Override
    @Transactional
    public void delete(String id) {
        log.info("Deleting meter: {}", id);
        meterRepository.delete(getMeter(id));
    }

    @Override
    public PageResponse<MeterResponse> search(String query, int page, int size, String sortBy, String sortDir) {
        log.info("Searching meters: {}", query);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(meterRepository.searchByMeterNumber(query, pageable).map(meterMapper::toResponse));
    }

    @Override
    @Transactional
    public MeterResponse activate(String id) {
        log.info("Activating meter: {}", id);
        Meter meter = getMeter(id);
        meter.setStatus(MeterStatus.ACTIVE);
        return meterMapper.toResponse(meterRepository.save(meter));
    }

    @Override
    @Transactional
    public MeterResponse deactivate(String id) {
        log.info("Deactivating meter: {}", id);
        Meter meter = getMeter(id);
        meter.setStatus(MeterStatus.INACTIVE);
        return meterMapper.toResponse(meterRepository.save(meter));
    }

    private void validateInstallationDate(LocalDate installationDate) {
        if (installationDate.isAfter(LocalDate.now())) {
            throw new com.utility.billing.exception.BusinessRuleViolationException(
                    "Installation date cannot be in the future");
        }
    }

    private Meter getMeter(String id) {
        return meterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meter not found: " + id));
    }
}
