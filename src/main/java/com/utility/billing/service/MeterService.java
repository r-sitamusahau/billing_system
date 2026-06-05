package com.utility.billing.service;

import com.utility.billing.dto.request.MeterRequest;
import com.utility.billing.dto.response.MeterResponse;
import com.utility.billing.dto.response.PageResponse;


/**
 * Service interface for utility meter management.
 */
public interface MeterService {

    MeterResponse create(MeterRequest request);

    PageResponse<MeterResponse> findAll(int page, int size, String sortBy, String sortDir);

    MeterResponse findById(String id);

    MeterResponse update(String id, MeterRequest request);

    void delete(String id);

    PageResponse<MeterResponse> search(String query, int page, int size, String sortBy, String sortDir);

    MeterResponse activate(String id);

    MeterResponse deactivate(String id);
}
