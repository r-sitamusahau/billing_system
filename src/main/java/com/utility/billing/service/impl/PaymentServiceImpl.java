package com.utility.billing.service.impl;

import com.utility.billing.dto.request.PaymentRequest;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.dto.response.PaymentResponse;
import com.utility.billing.entity.Bill;
import com.utility.billing.entity.Payment;
import com.utility.billing.entity.User;
import com.utility.billing.enums.BillStatus;
import com.utility.billing.exception.BusinessRuleViolationException;
import com.utility.billing.exception.ResourceNotFoundException;
import com.utility.billing.mapper.PaymentMapper;
import com.utility.billing.repository.BillProcedureRepository;
import com.utility.billing.repository.BillRepository;
import com.utility.billing.repository.PaymentRepository;
import com.utility.billing.security.CustomUserDetailsService;
import com.utility.billing.service.EmailService;
import com.utility.billing.service.PaymentService;
import com.utility.billing.util.AppConstants;
import com.utility.billing.util.PaginationUtil;
import com.utility.billing.util.SecurityUtils;
import com.utility.billing.util.SimpleIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Payment service supporting partial and full payments with balance reconciliation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final BillRepository billRepository;
    private final BillProcedureRepository billProcedureRepository;
    private final PaymentMapper paymentMapper;
    private final CustomUserDetailsService userDetailsService;
    private final EmailService emailService;
    private final SecurityUtils securityUtils;
    private final SimpleIdGenerator idGenerator;

    @Override
    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request) {
        log.info("Recording payment for bill: {}", request.getBillId());

        Bill bill = billRepository.findById(request.getBillId())
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));

        if (bill.getStatus() == BillStatus.PAID) {
            throw new BusinessRuleViolationException("Bill is already fully paid: " + bill.getBillNumber());
        }

        // Postpaid lifecycle: customer pays only after Finance approves the bill
        if (bill.getStatus() != BillStatus.APPROVED && bill.getStatus() != BillStatus.OVERDUE) {
            throw new BusinessRuleViolationException(
                    "Payments can only be recorded against APPROVED or OVERDUE bills. Current status: "
                            + bill.getStatus());
        }

        if (request.getAmountPaid().compareTo(bill.getOutstandingBalance()) > 0) {
            throw new BusinessRuleViolationException(
                    "Payment amount (" + request.getAmountPaid() + ") exceeds outstanding balance (" + bill.getOutstandingBalance() + ")");
        }

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User processor = userDetailsService.loadUserEntityByEmail(email);

        String reference = AppConstants.PAYMENT_REFERENCE_PREFIX + System.currentTimeMillis();
        Payment payment = Payment.builder()
                .id(idGenerator.nextPaymentId())
                .paymentReference(reference)
                .bill(bill)
                .customer(bill.getCustomer())
                .amountPaid(request.getAmountPaid())
                .paymentMethod(request.getPaymentMethod())
                .paymentDate(request.getPaymentDate())
                .processedBy(processor)
                .build();

        Payment saved = paymentRepository.save(payment);

        // Update outstanding balance and amount paid on the bill
        BigDecimal newAmountPaid = bill.getAmountPaid().add(request.getAmountPaid());
        BigDecimal newBalance = bill.getOutstandingBalance().subtract(request.getAmountPaid());
        bill.setAmountPaid(newAmountPaid);
        bill.setOutstandingBalance(newBalance);

        if (newBalance.compareTo(BigDecimal.ZERO) == 0) {
            // Full payment: stored procedure sets status=PAID, balance=0, inserts notification
            billProcedureRepository.markBillPaid(bill.getId());
            bill.setStatus(BillStatus.PAID);
            bill.setOutstandingBalance(BigDecimal.ZERO);
            bill.setAmountPaid(bill.getTotalAmount());
        }
        // Partial payment: status stays APPROVED (or OVERDUE) until balance reaches exactly zero

        billRepository.save(bill);

        emailService.sendPaymentReceivedEmail(
                bill.getCustomer().getEmail(),
                bill.getCustomer().getFullName(),
                request.getAmountPaid(),
                bill.getBillNumber(),
                newBalance);

        log.info("Payment recorded: {}", saved.getPaymentReference());
        return paymentMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> findAll(int page, int size, String sortBy, String sortDir) {
        log.info("Listing payments");
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(paymentRepository.findAll(pageable).map(paymentMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse findById(String id) {
        log.info("Finding payment: {}", id);
        return paymentMapper.toResponse(paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + id)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> findByBill(String billId, int page, int size, String sortBy, String sortDir) {
        log.info("Finding payments for bill: {}", billId);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(paymentRepository.findByBillId(billId, pageable).map(paymentMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> findByCustomer(String customerId, int page, int size, String sortBy, String sortDir) {
        log.info("Finding payments for customer: {}", customerId);
        securityUtils.verifyCustomerOwnership(customerId);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(paymentRepository.findByCustomerId(customerId, pageable).map(paymentMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> findMyPaymentHistory(int page, int size, String sortBy, String sortDir) {
        log.info("Finding payment history for current customer");
        String customerId = securityUtils.getCurrentCustomer().getId();
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(paymentRepository.findByCustomerId(customerId, pageable).map(paymentMapper::toResponse));
    }
}
