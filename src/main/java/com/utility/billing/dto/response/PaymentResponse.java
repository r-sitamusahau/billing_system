package com.utility.billing.dto.response;

import com.utility.billing.enums.PaymentMethod;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Response DTO for payment transaction records.
 */
@Data
public class PaymentResponse {

    private String id;
    private String paymentReference;
    private String billId;
    private String billNumber;
    private String customerId;
    private String customerName;
    private BigDecimal amountPaid;
    private PaymentMethod paymentMethod;
    private LocalDate paymentDate;
    private String processedById;
    private LocalDateTime createdAt;
}
