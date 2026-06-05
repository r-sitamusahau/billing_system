package com.utility.billing.dto.response;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Response DTO for a single tariff tier definition.
 */
@Data
public class TariffTierResponse {

    private String id;
    private BigDecimal minUnits;
    private BigDecimal maxUnits;
    private BigDecimal pricePerUnit;
}
