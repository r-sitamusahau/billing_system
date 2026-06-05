package com.utility.billing.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request DTO for capturing or updating meter readings.
 */
@Data
public class MeterReadingRequest {

    @NotNull(message = "Meter ID must not be null")
    private String meterId;

    @NotNull(message = "Previous reading must not be null")
    @DecimalMin(value = "0.0", message = "Previous reading must be non-negative")
    private BigDecimal previousReading;

    @NotNull(message = "Current reading must not be null")
    @DecimalMin(value = "0.0", message = "Current reading must be non-negative")
    private BigDecimal currentReading;

    @NotNull(message = "Reading date must not be null")
    private LocalDate readingDate;
}
