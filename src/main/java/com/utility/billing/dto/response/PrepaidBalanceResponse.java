package com.utility.billing.dto.response;

import com.utility.billing.enums.BillingModel;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Response DTO for prepaid meter balance inquiry.
 */
@Data
public class PrepaidBalanceResponse {

    private String meterId;
    private String meterNumber;
    private BillingModel billingModel;
    private BigDecimal prepaidBalance;
    private String customerId;
    private String customerName;
}
