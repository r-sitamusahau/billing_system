package com.utility.billing.service;

import com.utility.billing.dto.request.PaymentRequest;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.dto.response.PaymentResponse;


/**
 * Service interface for payment recording and reconciliation.
 */
public interface PaymentService {

    PaymentResponse recordPayment(PaymentRequest request);

    PageResponse<PaymentResponse> findAll(int page, int size, String sortBy, String sortDir);

    PaymentResponse findById(String id);

    PageResponse<PaymentResponse> findByBill(String billId, int page, int size, String sortBy, String sortDir);

    PageResponse<PaymentResponse> findByCustomer(String customerId, int page, int size, String sortBy, String sortDir);

    PageResponse<PaymentResponse> findMyPaymentHistory(int page, int size, String sortBy, String sortDir);
}
