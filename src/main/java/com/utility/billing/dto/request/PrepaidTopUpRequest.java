package com.utility.billing.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Request DTO for topping up prepaid meter balance.
 */
@Data
public class PrepaidTopUpRequest {

    @NotNull(message = "Meter ID must not be null")
    private String meterId;

    @NotNull(message = "Amount must not be null")
    @DecimalMin(value = "0.01", message = "Top-up amount must be greater than zero")
    private BigDecimal amount;
}
