package com.utility.billing.dto.response;

import com.utility.billing.enums.MeterType;
import com.utility.billing.enums.TariffType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for tariff configuration including tiers.
 */
@Data
public class TariffResponse {

    private String id;
    private String name;
    private MeterType meterType;
    private TariffType tariffType;
    private BigDecimal unitPrice;
    private BigDecimal fixedCharge;
    private BigDecimal vatPercentage;
    private BigDecimal latePenaltyPercentage;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private Boolean isActive;
    private Integer version;
    private List<TariffTierResponse> tiers;
    private LocalDateTime createdAt;
}
