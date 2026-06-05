package com.utility.billing.service;

import com.utility.billing.dto.request.TariffRequest;
import com.utility.billing.dto.request.TariffTierRequest;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.dto.response.TariffResponse;
import com.utility.billing.dto.response.TariffTierResponse;

import java.util.List;

/**
 * Service interface for tariff and tier configuration management.
 */
public interface TariffService {

    TariffResponse create(TariffRequest request);

    PageResponse<TariffResponse> findAll(int page, int size, String sortBy, String sortDir);

    TariffResponse findById(String id);

    TariffResponse update(String id, TariffRequest request);

    void delete(String id);

    TariffTierResponse addTier(String tariffId, TariffTierRequest request);

    List<TariffTierResponse> getTiers(String tariffId);

    void deleteTier(String tierId);
}
