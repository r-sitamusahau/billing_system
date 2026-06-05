package com.utility.billing.service;

import com.utility.billing.dto.request.MeterReadingRequest;
import com.utility.billing.dto.response.MeterReadingResponse;
import com.utility.billing.dto.response.PageResponse;


/**
 * Service interface for meter reading capture and management.
 */
public interface MeterReadingService {

    MeterReadingResponse create(MeterReadingRequest request);

    PageResponse<MeterReadingResponse> findAll(int page, int size, String sortBy, String sortDir);

    MeterReadingResponse findById(String id);

    PageResponse<MeterReadingResponse> findByMeter(String meterId, int page, int size, String sortBy, String sortDir);

    MeterReadingResponse update(String id, MeterReadingRequest request);

    void delete(String id);
}
