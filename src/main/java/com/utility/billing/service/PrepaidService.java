package com.utility.billing.service;

import com.utility.billing.dto.request.PrepaidTopUpRequest;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.dto.response.PrepaidBalanceResponse;
import com.utility.billing.dto.response.PrepaidTransactionResponse;


/**
 * Service interface for prepaid billing — top-ups, balance inquiry, and deductions.
 */
public interface PrepaidService {

    PrepaidTransactionResponse topUp(PrepaidTopUpRequest request);

    PrepaidBalanceResponse getBalance(String meterId);

    PageResponse<PrepaidTransactionResponse> getMyTransactions(int page, int size, String sortBy, String sortDir);

    PageResponse<PrepaidTransactionResponse> getTransactionsByMeter(String meterId, int page, int size, String sortBy, String sortDir);
}
