package com.utility.billing.dto.response;

import com.utility.billing.enums.PrepaidTransactionType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for prepaid top-up and deduction transactions.
 */
@Data
public class PrepaidTransactionResponse {

    private String id;
    private String meterId;
    private String meterNumber;
    private String customerId;
    private PrepaidTransactionType transactionType;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private String reference;
    private LocalDateTime createdAt;
}
