package com.utility.billing.dto.response;

import com.utility.billing.enums.BillStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Response DTO for utility bill details.
 */
@Data
public class BillResponse {

    private String id;
    private String billNumber;
    private String customerId;
    private String customerName;
    private String meterId;
    private String meterNumber;
    private String meterReadingId;
    private Integer billingMonth;
    private Integer billingYear;
    private BigDecimal consumptionAmount;
    private BigDecimal consumptionCharge;
    private BigDecimal unitPrice;
    private BigDecimal fixedCharge;
    private BigDecimal vatAmount;
    private BigDecimal penaltyAmount;
    private BigDecimal totalAmount;
    private BigDecimal amountPaid;
    private BigDecimal outstandingBalance;
    private BillStatus status;
    private LocalDate dueDate;
    private String approvedById;
    private LocalDateTime createdAt;
}
