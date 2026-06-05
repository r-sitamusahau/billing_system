package com.utility.billing.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Request DTO for adding a tier to a tiered tariff.
 */
@Data
public class TariffTierRequest {

    @NotNull(message = "Minimum units must not be null")
    @DecimalMin(value = "0.0", message = "Minimum units must be non-negative")
    private BigDecimal minUnits;

    private BigDecimal maxUnits;

    @NotNull(message = "Price per unit must not be null")
    @DecimalMin(value = "0.0", message = "Price per unit must be non-negative")
    private BigDecimal pricePerUnit;
}
