package com.utility.billing.util;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

/**
 * Immutable breakdown of a postpaid utility bill calculation.
 */
@Value
@Builder
public class PostpaidBillBreakdown {

    BigDecimal consumptionUnits;
    BigDecimal unitPrice;
    BigDecimal baseAmount;
    BigDecimal fixedCharge;
    BigDecimal vatAmount;
    BigDecimal penaltyAmount;
    BigDecimal totalAmount;
    boolean previousBillUnpaid;
}
