package com.utility.billing.dto.request;

import com.utility.billing.enums.MeterType;
import com.utility.billing.enums.TariffType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request DTO for creating or updating tariff configurations.
 */
@Data
public class TariffRequest {

    @NotBlank(message = "Tariff name must not be blank")
    private String name;

    @NotNull(message = "Meter type must not be null")
    private MeterType meterType;

    @NotNull(message = "Tariff type must not be null")
    private TariffType tariffType;

    @DecimalMin(value = "0.0", message = "Unit price must be non-negative")
    private BigDecimal unitPrice;

    @NotNull(message = "Fixed charge must not be null")
    @DecimalMin(value = "0.0", message = "Fixed charge must be non-negative")
    private BigDecimal fixedCharge;

    @NotNull(message = "VAT percentage must not be null")
    @DecimalMin(value = "0.0", message = "VAT percentage must be non-negative")
    private BigDecimal vatPercentage;

    @NotNull(message = "Late penalty percentage must not be null")
    @DecimalMin(value = "0.0", message = "Late penalty percentage must be non-negative")
    private BigDecimal latePenaltyPercentage;

    @NotNull(message = "Effective from date must not be null")
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @NotNull(message = "Active flag must not be null")
    private Boolean isActive;
}
