package com.utility.billing.dto.response;

import com.utility.billing.enums.BillingModel;
import com.utility.billing.enums.MeterStatus;
import com.utility.billing.enums.MeterType;

import java.math.BigDecimal;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Response DTO for utility meter details.
 */
@Data
public class MeterResponse {

    private String id;
    private String meterNumber;
    private MeterType meterType;
    private LocalDate installationDate;
    private MeterStatus status;
    private BillingModel billingModel;
    private BigDecimal prepaidBalance;
    private String customerId;
    private String customerName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
