package com.utility.billing.dto.request;

import com.utility.billing.enums.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request DTO for recording a customer payment against a bill.
 */
@Data
public class PaymentRequest {

    @NotNull(message = "Bill ID must not be null")
    private String billId;

    @NotNull(message = "Amount paid must not be null")
    @DecimalMin(value = "0.01", message = "Amount paid must be greater than zero")
    private BigDecimal amountPaid;

    @NotNull(message = "Payment method must not be null")
    private PaymentMethod paymentMethod;

    @NotNull(message = "Payment date must not be null")
    private LocalDate paymentDate;
}
