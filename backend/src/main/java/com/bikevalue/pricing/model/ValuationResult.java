package com.bikevalue.pricing.model;

import java.math.BigDecimal;
import java.util.List;

public record ValuationResult(
        String pricingVersion,
        BigDecimal exShowroomPrice,
        int ageMonths,
        BigDecimal remainingFraction,
        BigDecimal depreciatedBasePrice,
        BigDecimal rawAdjustmentPercent,
        BigDecimal clampedAdjustmentPercent,
        BigDecimal unroundedValue,
        BigDecimal marketPrice,
        BigDecimal buyPrice,
        BigDecimal sellPrice,
        BigDecimal quickSalePrice,
        BigDecimal negotiationRangeMin,
        BigDecimal negotiationRangeMax,
        int confidenceScore,
        ConfidenceLevel confidenceLevel,
        List<String> confidenceReasons,
        List<BreakdownLine> breakdown
) {
}
