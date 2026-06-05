package com.utility.billing.util;

import com.utility.billing.entity.Tariff;
import com.utility.billing.entity.TariffTier;
import com.utility.billing.enums.TariffType;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Utility for calculating consumption charges and total bill amounts from tariffs.
 */
public final class BillingCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private BillingCalculator() {
    }

    /**
     * Full postpaid bill: base + fixed + VAT + penalty (only if a prior bill is still unpaid).
     */
    public static PostpaidBillBreakdown calculatePostpaidBill(Tariff tariff, BigDecimal consumptionUnits,
                                                               boolean previousBillUnpaid) {
        BigDecimal baseAmount = calculateConsumptionCharge(tariff, consumptionUnits);
        BigDecimal fixedCharge = tariff.getFixedCharge();
        BigDecimal subtotalBeforeVat = baseAmount.add(fixedCharge);
        BigDecimal vatAmount = subtotalBeforeVat.multiply(tariff.getVatPercentage())
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal amountBeforePenalty = subtotalBeforeVat.add(vatAmount);

        BigDecimal penaltyAmount = BigDecimal.ZERO;
        if (previousBillUnpaid && tariff.getLatePenaltyPercentage().compareTo(BigDecimal.ZERO) > 0) {
            penaltyAmount = amountBeforePenalty.multiply(tariff.getLatePenaltyPercentage())
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        }

        BigDecimal totalAmount = amountBeforePenalty.add(penaltyAmount);
        BigDecimal unitPrice = tariff.getTariffType() == TariffType.FLAT
                ? tariff.getUnitPrice()
                : (consumptionUnits.compareTo(BigDecimal.ZERO) > 0
                ? baseAmount.divide(consumptionUnits, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        return PostpaidBillBreakdown.builder()
                .consumptionUnits(consumptionUnits)
                .unitPrice(unitPrice)
                .baseAmount(baseAmount)
                .fixedCharge(fixedCharge)
                .vatAmount(vatAmount)
                .penaltyAmount(penaltyAmount)
                .totalAmount(totalAmount)
                .previousBillUnpaid(previousBillUnpaid)
                .build();
    }

    public static BigDecimal calculateConsumptionCharge(Tariff tariff, BigDecimal consumption) {
        if (tariff.getTariffType() == TariffType.FLAT) {
            return consumption.multiply(tariff.getUnitPrice()).setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal remaining = consumption;
        BigDecimal total = BigDecimal.ZERO;
        for (TariffTier tier : tariff.getTiers()) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal tierMax = tier.getMaxUnits() != null ? tier.getMaxUnits() : consumption;
            BigDecimal tierUnits = remaining.min(tierMax.subtract(tier.getMinUnits()).add(BigDecimal.ONE));
            if (tierUnits.compareTo(BigDecimal.ZERO) > 0) {
                total = total.add(tierUnits.multiply(tier.getPricePerUnit()));
                remaining = remaining.subtract(tierUnits);
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateTotalAmount(Tariff tariff, BigDecimal consumption) {
        BigDecimal consumptionCharge = calculateConsumptionCharge(tariff, consumption);
        BigDecimal subtotal = consumptionCharge.add(tariff.getFixedCharge());
        BigDecimal vat = subtotal.multiply(tariff.getVatPercentage())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return subtotal.add(vat);
    }
}
