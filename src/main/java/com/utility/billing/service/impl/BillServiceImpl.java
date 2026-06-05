package com.utility.billing.service.impl;

import com.utility.billing.dto.request.BillGenerateRequest;
import com.utility.billing.dto.response.BillResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.entity.*;
import com.utility.billing.enums.BillStatus;
import com.utility.billing.enums.BillingModel;
import com.utility.billing.enums.CustomerStatus;
import com.utility.billing.enums.MeterStatus;
import com.utility.billing.exception.BusinessRuleViolationException;
import com.utility.billing.exception.ResourceNotFoundException;
import com.utility.billing.exception.UnauthorizedException;
import com.utility.billing.mapper.BillMapper;
import com.utility.billing.repository.BillProcedureRepository;
import com.utility.billing.repository.BillRepository;
import com.utility.billing.repository.MeterReadingRepository;
import com.utility.billing.repository.TariffRepository;
import com.utility.billing.security.CustomUserDetailsService;
import com.utility.billing.service.BillService;
import com.utility.billing.service.EmailService;
import com.utility.billing.util.AppConstants;
import com.utility.billing.util.BillingCalculator;
import com.utility.billing.util.PaginationUtil;
import com.utility.billing.util.PostpaidBillBreakdown;
import com.utility.billing.util.SecurityUtils;
import com.utility.billing.util.SimpleIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Bill generation service computing charges from active tariffs and meter readings.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BillServiceImpl implements BillService {

    private final BillRepository billRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final TariffRepository tariffRepository;
    private final BillProcedureRepository billProcedureRepository;
    private final BillMapper billMapper;
    private final CustomUserDetailsService userDetailsService;
    private final EmailService emailService;
    private final SecurityUtils securityUtils;
    private final SimpleIdGenerator idGenerator;

    @Value("${billing.due-days:30}")
    private int dueDays;

    @Override
    @Transactional
    public BillResponse generateBill(BillGenerateRequest request) {
        log.info("Generating bill for reading: {}", request.getMeterReadingId());

        MeterReading reading = meterReadingRepository.findById(request.getMeterReadingId())
                .orElseThrow(() -> new ResourceNotFoundException("Meter reading not found"));

        if (billRepository.existsByMeterReadingId(reading.getId())) {
            throw new BusinessRuleViolationException("Bill already exists for this meter reading");
        }

        Meter meter = reading.getMeter();
        Customer customer = meter.getCustomer();

        if (meter.getBillingModel() == BillingModel.PREPAID) {
            throw new BusinessRuleViolationException(
                    "Prepaid meters are billed via balance deduction, not monthly bills: " + meter.getMeterNumber());
        }

        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new BusinessRuleViolationException("Cannot generate bill for inactive customer: " + customer.getFullName());
        }

        if (meter.getStatus() != MeterStatus.ACTIVE) {
            throw new BusinessRuleViolationException("Cannot generate bill for inactive meter: " + meter.getMeterNumber());
        }

        Tariff tariff = tariffRepository.findActiveTariffForDate(meter.getMeterType(), reading.getReadingDate())
                .orElseThrow(() -> new BusinessRuleViolationException(
                        "No active tariff found for meter type: " + meter.getMeterType()));

        // Consumption = current reading − previous reading (captured on the meter reading)
        BigDecimal consumptionUnits = reading.getConsumption();

        // Penalty applies only when a prior bill for this meter is still unpaid
        boolean previousBillUnpaid = billRepository.existsPriorUnpaidBill(
                meter.getId(), reading.getReadingYear(), reading.getReadingMonth());

        PostpaidBillBreakdown breakdown = BillingCalculator.calculatePostpaidBill(
                tariff, consumptionUnits, previousBillUnpaid);

        String billNumber = AppConstants.BILL_NUMBER_PREFIX + System.currentTimeMillis();
        LocalDate dueDate = LocalDate.now().plusDays(dueDays);

        Bill bill = Bill.builder()
                .id(idGenerator.nextBillId())
                .billNumber(billNumber)
                .customer(customer)
                .meter(meter)
                .meterReading(reading)
                .billingMonth(reading.getReadingMonth())
                .billingYear(reading.getReadingYear())
                .consumptionAmount(consumptionUnits)
                .consumptionCharge(breakdown.getBaseAmount())
                .unitPrice(breakdown.getUnitPrice())
                .fixedCharge(breakdown.getFixedCharge())
                .vatAmount(breakdown.getVatAmount())
                .penaltyAmount(breakdown.getPenaltyAmount())
                .totalAmount(breakdown.getTotalAmount())
                .amountPaid(BigDecimal.ZERO)
                .outstandingBalance(breakdown.getTotalAmount())
                .status(BillStatus.PENDING)
                .dueDate(dueDate)
                .build();

        Bill saved = billRepository.save(bill);

        // DB trigger inserts BILL_GENERATED notification; email confirms bill to customer
        String monthYear = Month.of(reading.getReadingMonth())
                .getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + reading.getReadingYear();
        emailService.sendBillGeneratedEmail(
                customer.getEmail(), customer.getFullName(), monthYear, breakdown.getTotalAmount());

        log.info("Bill generated: {} total={} FRW (base={} + fixed={} + vat={} + penalty={})",
                saved.getBillNumber(), breakdown.getTotalAmount(), breakdown.getBaseAmount(),
                breakdown.getFixedCharge(), breakdown.getVatAmount(), breakdown.getPenaltyAmount());
        return billMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BillResponse> findAll(BillStatus status, Integer month, Integer year,
                                              int page, int size, String sortBy, String sortDir) {
        log.info("Listing bills with filters status={}, month={}, year={}", status, month, year);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);

        if (securityUtils.isCustomer()) {
            String customerId = securityUtils.getCurrentCustomer().getId();
            return PageResponse.from(
                    billRepository.findWithFiltersForCustomer(customerId, status, month, year, pageable)
                            .map(billMapper::toResponse));
        }

        return PageResponse.from(billRepository.findWithFilters(status, month, year, pageable).map(billMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public BillResponse findById(String id) {
        log.info("Finding bill: {}", id);
        Bill bill = getBill(id);
        verifyBillAccess(bill);
        return billMapper.toResponse(bill);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BillResponse> findByCustomer(String customerId, int page, int size, String sortBy, String sortDir) {
        log.info("Finding bills for customer: {}", customerId);
        securityUtils.verifyCustomerOwnership(customerId);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(billRepository.findByCustomerId(customerId, pageable).map(billMapper::toResponse));
    }

    @Override
    @Transactional
    public BillResponse approve(String id) {
        log.info("Approving bill: {}", id);
        Bill bill = getBill(id);
        if (bill.getStatus() != BillStatus.PENDING) {
            throw new BusinessRuleViolationException(
                    "Only PENDING bills can be approved. Current status: " + bill.getStatus());
        }
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User approver = userDetailsService.loadUserEntityByEmail(email);
        bill.setStatus(BillStatus.APPROVED);
        bill.setApprovedBy(approver);
        return billMapper.toResponse(billRepository.save(bill));
    }

    @Override
    @Transactional
    public BillResponse markOverdue(String id) {
        log.info("Marking bill overdue: {}", id);
        Bill bill = getBill(id);
        if (bill.getStatus() != BillStatus.APPROVED) {
            throw new BusinessRuleViolationException(
                    "Only APPROVED bills can be marked overdue. Current status: " + bill.getStatus());
        }
        if (!bill.getDueDate().isBefore(LocalDate.now())) {
            throw new BusinessRuleViolationException(
                    "Bill due date (" + bill.getDueDate() + ") has not passed yet");
        }
        bill.setStatus(BillStatus.OVERDUE);

        Tariff tariff = tariffRepository.findActiveTariffForDate(bill.getMeter().getMeterType(), LocalDate.now())
                .orElse(null);
        if (tariff != null && tariff.getLatePenaltyPercentage().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal penalty = bill.getOutstandingBalance()
                    .multiply(tariff.getLatePenaltyPercentage())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            bill.setPenaltyAmount(bill.getPenaltyAmount().add(penalty));
            bill.setTotalAmount(bill.getTotalAmount().add(penalty));
            bill.setOutstandingBalance(bill.getOutstandingBalance().add(penalty));
        }

        Bill saved = billRepository.save(bill);
        emailService.sendOverdueReminderEmail(
                saved.getCustomer().getEmail(),
                saved.getCustomer().getFullName(),
                saved.getBillNumber(),
                saved.getOutstandingBalance());

        return billMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void processOverdueBills() {
        log.info("Processing overdue bills via stored procedure");
        billProcedureRepository.processOverdueBills();
    }

    private void verifyBillAccess(Bill bill) {
        if (securityUtils.isCustomer()) {
            String customerId = securityUtils.getCurrentCustomer().getId();
            if (!bill.getCustomer().getId().equals(customerId)) {
                throw new UnauthorizedException("Access denied: you can only view your own bills");
            }
        }
    }

    private Bill getBill(String id) {
        return billRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + id));
    }
}
