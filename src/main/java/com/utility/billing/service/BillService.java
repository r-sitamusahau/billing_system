package com.utility.billing.service;

import com.utility.billing.dto.request.BillGenerateRequest;
import com.utility.billing.dto.response.BillResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.enums.BillStatus;


/**
 * Service interface for bill generation, approval, and management.
 */
public interface BillService {

    BillResponse generateBill(BillGenerateRequest request);

    PageResponse<BillResponse> findAll(BillStatus status, Integer month, Integer year,
                                       int page, int size, String sortBy, String sortDir);

    BillResponse findById(String id);

    PageResponse<BillResponse> findByCustomer(String customerId, int page, int size, String sortBy, String sortDir);

    BillResponse approve(String id);

    BillResponse markOverdue(String id);

    void processOverdueBills();
}
