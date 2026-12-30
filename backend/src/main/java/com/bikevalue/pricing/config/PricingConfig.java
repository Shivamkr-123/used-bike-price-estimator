package com.bikevalue.pricing.config;

import com.bikevalue.pricing.model.AccidentHistory;
import com.bikevalue.pricing.model.BatteryCondition;
import com.bikevalue.pricing.model.BikeCategory;
import com.bikevalue.pricing.model.ConditionGrade;
import com.bikevalue.pricing.model.InsuranceStatus;
import com.bikevalue.pricing.model.ServiceHistory;
import com.bikevalue.pricing.model.TyreCondition;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Immutable pricing configuration holding all weights, depreciation rates,
 * caps, floors, rounding increment, and confidence penalties.
 * Loaded from pricing-config.yml in the Spring Boot app, or via defaultConfig() in pure Java tests.
 */
public record PricingConfig(
        String version,
        DepreciationConfig depreciation,
        Map<BikeCategory, Integer> annualKmByCategory,
        List<KmBand> kmBands,
        BigDecimal kmOverMaxPercent,
        Map<Integer, BigDecimal> ownersPercent,
        Map<ConditionGrade, BigDecimal> enginePercent,
        Map<ConditionGrade, BigDecimal> exteriorPercent,
        Map<TyreCondition, BigDecimal> tyresPercent,
        Map<BatteryCondition, BigDecimal> batteryPercent,
        Map<ServiceHistory, BigDecimal> servicePercent,
        Map<AccidentHistory, BigDecimal> accidentPercent,
        Map<InsuranceStatus, BigDecimal> insurancePercent,
        BigDecimal commercialUsagePercent,
        BigDecimal modifiedPercent,
        BigDecimal noRcPercent,
        BigDecimal loanWithoutNocPercent,
        BigDecimal otherStatePercent,
        BigDecimal age15PlusPercent,
        Map<Integer, BigDecimal> cityTierPercent,
        Map<String, BigDecimal> brandPercent,
        BigDecimal minAdjustmentPercent,
        BigDecimal maxAdjustmentPercent,
        BigDecimal minValueFloorFraction,
        BigDecimal roundingIncrement,
        BigDecimal buyMultiplier,
        BigDecimal sellMultiplier,
        BigDecimal quickSaleMultiplier,
        ConfidenceConfig confidence
) {

    public record DepreciationConfig(
            BigDecimal year1StartRemaining,
            BigDecimal year1Drop,
            BigDecimal year2Rate,
            BigDecimal year3Rate,
            BigDecimal years4To5Rate,
            BigDecimal year6PlusRate,
            BigDecimal floorFraction
    ) {
    }

    public record KmBand(BigDecimal maxRatio, BigDecimal percent) {
    }

    public record ConfidenceConfig(
            int servicePartialPenalty,
            int serviceNonePenalty,
            int accidentUnknownPenalty,
            int noRcPenalty,
            int threePlusOwnersPenalty,
            int monthMissingPenalty,
            int ageOver10YearsPenalty,
            int kmOutlierPenalty,
            BigDecimal kmOutlierMinRatio,
            BigDecimal kmOutlierMaxRatio,
            int modifiedPenalty,
            int highThreshold,
            int mediumThreshold
    ) {
    }

    public static PricingConfig defaultConfig() {
        return new PricingConfig(
                "v1.0",
                new DepreciationConfig(
                        bd("0.95"),
                        bd("0.10"),
                        bd("0.10"),
                        bd("0.09"),
                        bd("0.08"),
                        bd("0.06"),
                        bd("0.15")
                ),
                Map.of(
                        BikeCategory.COMMUTER, 9000,
                        BikeCategory.STREET, 8000,
                        BikeCategory.SPORTS, 7000,
                        BikeCategory.CRUISER, 7000
                ),
                List.of(
                        new KmBand(bd("0.5"), bd("5")),
                        new KmBand(bd("0.8"), bd("2")),
                        new KmBand(bd("1.2"), bd("0")),
                        new KmBand(bd("1.5"), bd("-5")),
                        new KmBand(bd("2.0"), bd("-10"))
                ),
                bd("-15"),
                Map.of(
                        1, bd("0"),
                        2, bd("-5"),
                        3, bd("-10"),
                        4, bd("-15")
                ),
                Map.of(
                        ConditionGrade.EXCELLENT, bd("5"),
                        ConditionGrade.GOOD, bd("2"),
                        ConditionGrade.AVERAGE, bd("-5"),
                        ConditionGrade.POOR, bd("-15")
                ),
                Map.of(
                        ConditionGrade.EXCELLENT, bd("2"),
                        ConditionGrade.GOOD, bd("0"),
                        ConditionGrade.AVERAGE, bd("-3"),
                        ConditionGrade.POOR, bd("-8")
                ),
                Map.of(
                        TyreCondition.NEW, bd("2"),
                        TyreCondition.GOOD, bd("0"),
                        TyreCondition.REPLACE, bd("-3")
                ),
                Map.of(
                        BatteryCondition.GOOD, bd("1"),
                        BatteryCondition.AVERAGE, bd("0"),
                        BatteryCondition.REPLACE, bd("-2")
                ),
                Map.of(
                        ServiceHistory.COMPLETE, bd("3"),
                        ServiceHistory.PARTIAL, bd("0"),
                        ServiceHistory.NONE, bd("-4")
                ),
                Map.of(
                        AccidentHistory.NONE, bd("0"),
                        AccidentHistory.MINOR, bd("-5"),
                        AccidentHistory.MAJOR, bd("-15"),
                        AccidentHistory.UNKNOWN, bd("-3")
                ),
                Map.of(
                        InsuranceStatus.VALID, bd("1"),
                        InsuranceStatus.EXPIRED, bd("-2")
                ),
                bd("-8"),
                bd("-3"),
                bd("-10"),
                bd("-3"),
                bd("-4"),
                bd("-15"),
                Map.of(
                        1, bd("2"),
                        2, bd("0"),
                        3, bd("-2")
                ),
                Map.of(
                        "Royal Enfield", bd("3"),
                        "Honda", bd("2"),
                        "Hero", bd("2"),
                        "KTM", bd("-2")
                ),
                bd("-40"),
                bd("12"),
                bd("0.10"),
                bd("500"),
                bd("0.93"),
                bd("1.05"),
                bd("0.90"),
                new ConfidenceConfig(
                        8,
                        15,
                        15,
                        25,
                        10,
                        5,
                        15,
                        20,
                        bd("0.2"),
                        bd("2.5"),
                        5,
                        80,
                        60
                )
        );
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
