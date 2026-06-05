package com.utility.billing.service;

import com.utility.billing.dto.request.CustomerRequest;
import com.utility.billing.dto.response.BillResponse;
import com.utility.billing.dto.response.CustomerResponse;
import com.utility.billing.dto.response.MeterResponse;
import com.utility.billing.dto.response.PageResponse;


/**
 * Service interface for customer management operations.
 */
public interface CustomerService {

    CustomerResponse create(CustomerRequest request);

    PageResponse<CustomerResponse> findAll(int page, int size, String sortBy, String sortDir);

    CustomerResponse findById(String id);

    CustomerResponse update(String id, CustomerRequest request);

    void delete(String id);

    PageResponse<CustomerResponse> search(String query, int page, int size, String sortBy, String sortDir);

    PageResponse<MeterResponse> getMeters(String customerId, int page, int size, String sortBy, String sortDir);

    PageResponse<BillResponse> getBills(String customerId, int page, int size, String sortBy, String sortDir);
}
