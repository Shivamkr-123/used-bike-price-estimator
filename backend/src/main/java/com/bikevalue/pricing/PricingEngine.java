package com.bikevalue.pricing;

import com.bikevalue.pricing.config.InvalidValuationInputException;
import com.bikevalue.pricing.config.PricingConfig;
import com.bikevalue.pricing.config.PricingConfig.ConfidenceConfig;
import com.bikevalue.pricing.config.PricingConfig.DepreciationConfig;
import com.bikevalue.pricing.config.PricingConfig.KmBand;
import com.bikevalue.pricing.model.AccidentHistory;
import com.bikevalue.pricing.model.BreakdownLine;
import com.bikevalue.pricing.model.ConfidenceLevel;
import com.bikevalue.pricing.model.ServiceHistory;
import com.bikevalue.pricing.model.UsageType;
import com.bikevalue.pricing.model.ValuationInput;
import com.bikevalue.pricing.model.ValuationResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure Java, deterministic pricing engine for used petrol motorcycles.
 * Zero Spring/JPA dependencies. All weights come from PricingConfig and
 * "today" comes from an injected Clock.
 */
public class PricingEngine {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final BigDecimal TWELVE = BigDecimal.valueOf(12);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int DEFAULT_REGISTRATION_MONTH = 6;
    private static final int MIN_REGISTRATION_YEAR = 1990;
    private static final int MAX_KM_DRIVEN = 500_000;
    private static final int CALC_SCALE = 10;
    private static final int MONEY_SCALE = 2;

    private final PricingConfig config;
    private final Clock clock;

    public PricingEngine(PricingConfig config, Clock clock) {
        if (config == null) {
            throw new IllegalArgumentException("PricingConfig must not be null");
        }
        if (clock == null) {
            throw new IllegalArgumentException("Clock must not be null");
        }
        this.config = config;
        this.clock = clock;
    }

    public ValuationResult calculate(ValuationInput input) {
        validate(input);

        LocalDate today = LocalDate.now(clock);
        YearMonth currentYm = YearMonth.from(today);
        boolean monthMissing = input.registrationMonth() == null;
        int effectiveMonth = monthMissing ? DEFAULT_REGISTRATION_MONTH : input.registrationMonth();
        YearMonth regYm = YearMonth.of(input.registrationYear(), effectiveMonth);

        int ageMonths = Math.max(0, monthsBetween(regYm, currentYm));
        BigDecimal price = input.exShowroomPrice().setScale(MONEY_SCALE, RoundingMode.HALF_UP);

        // 1. Depreciation: remaining fraction R and base depreciated value A
        BigDecimal remainingFraction = calculateRemainingFraction(ageMonths);
        BigDecimal depFloor = price.multiply(config.depreciation().floorFraction())
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal rawDepreciated = price.multiply(remainingFraction)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        boolean depFloorApplied = rawDepreciated.compareTo(depFloor) < 0;
        BigDecimal baseA = depFloorApplied ? depFloor : rawDepreciated;

        List<BreakdownLine> breakdown = new ArrayList<>();
        BigDecimal depreciationImpact = baseA.subtract(price);
        BigDecimal depreciationPercent = BigDecimal.ONE.subtract(remainingFraction)
                .multiply(HUNDRED)
                .negate()
                .setScale(2, RoundingMode.HALF_UP);
        String depReason = depFloorApplied
                ? String.format("Age %d months; floored at %s%% of ex-showroom price",
                ageMonths, formatPercent(config.depreciation().floorFraction().multiply(HUNDRED)))
                : String.format("Age %d months (%s%% of ex-showroom price remaining)",
                ageMonths, formatPercent(remainingFraction.multiply(HUNDRED)));
        breakdown.add(new BreakdownLine("Depreciation", depreciationPercent, depreciationImpact, depReason));

        // 2. Additive % adjustments (each is % of A, summed not compounded)
        BigDecimal rawAdjustmentPercent = ZERO;
        BigDecimal runningTotal = baseA;

        // KM usage ratio
        BigDecimal kmRatio = calculateKmRatio(input, ageMonths);
        BigDecimal kmPct = resolveKmPercent(kmRatio);
        rawAdjustmentPercent = rawAdjustmentPercent.add(kmPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "KM driven", kmPct,
                String.format("%d km driven (usage ratio %s× expected for %s)",
                        input.kmDriven(), kmRatio.setScale(2, RoundingMode.HALF_UP), input.category().name().toLowerCase())
        );

        // Owners
        int ownerKey = Math.min(input.owners(), 4);
        BigDecimal ownersPct = config.ownersPercent().getOrDefault(ownerKey, ZERO);
        rawAdjustmentPercent = rawAdjustmentPercent.add(ownersPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Ownership", ownersPct,
                input.owners() >= 4 ? "4+ previous owners" : input.owners() + (input.owners() == 1 ? " owner" : " owners")
        );

        // Engine condition
        BigDecimal enginePct = config.enginePercent().getOrDefault(input.engineCondition(), ZERO);
        rawAdjustmentPercent = rawAdjustmentPercent.add(enginePct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Engine condition", enginePct,
                "Engine rated " + input.engineCondition().name().toLowerCase()
        );

        // Exterior condition
        BigDecimal exteriorPct = config.exteriorPercent().getOrDefault(input.exteriorCondition(), ZERO);
        rawAdjustmentPercent = rawAdjustmentPercent.add(exteriorPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Exterior condition", exteriorPct,
                "Exterior rated " + input.exteriorCondition().name().toLowerCase()
        );

        // Tyres
        BigDecimal tyresPct = config.tyresPercent().getOrDefault(input.tyreCondition(), ZERO);
        rawAdjustmentPercent = rawAdjustmentPercent.add(tyresPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Tyres", tyresPct,
                "Tyres condition: " + input.tyreCondition().name().toLowerCase()
        );

        // Battery
        BigDecimal batteryPct = config.batteryPercent().getOrDefault(input.batteryCondition(), ZERO);
        rawAdjustmentPercent = rawAdjustmentPercent.add(batteryPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Battery", batteryPct,
                "Battery condition: " + input.batteryCondition().name().toLowerCase()
        );

        // Service history
        BigDecimal servicePct = config.servicePercent().getOrDefault(input.serviceHistory(), ZERO);
        rawAdjustmentPercent = rawAdjustmentPercent.add(servicePct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Service history", servicePct,
                "Service history: " + input.serviceHistory().name().toLowerCase()
        );

        // Accident history
        BigDecimal accidentPct = config.accidentPercent().getOrDefault(input.accidentHistory(), ZERO);
        rawAdjustmentPercent = rawAdjustmentPercent.add(accidentPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Accident history", accidentPct,
                "Accident history: " + input.accidentHistory().name().toLowerCase()
        );

        // Insurance
        BigDecimal insurancePct = config.insurancePercent().getOrDefault(input.insuranceStatus(), ZERO);
        rawAdjustmentPercent = rawAdjustmentPercent.add(insurancePct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Insurance", insurancePct,
                "Insurance is " + input.insuranceStatus().name().toLowerCase()
        );

        // Usage type
        BigDecimal usagePct = input.usageType() == UsageType.COMMERCIAL ? config.commercialUsagePercent() : ZERO;
        rawAdjustmentPercent = rawAdjustmentPercent.add(usagePct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Usage type", usagePct,
                input.usageType() == UsageType.COMMERCIAL ? "Commercial use" : "Personal use"
        );

        // Modified
        BigDecimal modifiedPct = input.modified() ? config.modifiedPercent() : ZERO;
        rawAdjustmentPercent = rawAdjustmentPercent.add(modifiedPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Modifications", modifiedPct,
                input.modified() ? "Aftermarket modifications present" : "Stock / unmodified"
        );

        // RC available
        BigDecimal rcPct = input.rcAvailable() ? ZERO : config.noRcPercent();
        rawAdjustmentPercent = rawAdjustmentPercent.add(rcPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "RC availability", rcPct,
                input.rcAvailable() ? "Original RC available" : "RC not available"
        );

        // Loan without NOC
        BigDecimal loanPct = input.loanWithoutNoc() ? config.loanWithoutNocPercent() : ZERO;
        rawAdjustmentPercent = rawAdjustmentPercent.add(loanPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Loan / NOC", loanPct,
                input.loanWithoutNoc() ? "Active loan without NOC" : "No active loan / NOC available"
        );

        // Other-state registration
        String regState = input.registrationState() == null || input.registrationState().isBlank()
                ? input.cityState()
                : input.registrationState();
        boolean otherState = !regState.trim().equalsIgnoreCase(input.cityState().trim());
        BigDecimal statePct = otherState ? config.otherStatePercent() : ZERO;
        rawAdjustmentPercent = rawAdjustmentPercent.add(statePct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Registration state", statePct,
                otherState
                        ? String.format("Registered in %s, valued in %s (other state)", regState.trim(), input.cityState().trim())
                        : String.format("Same state registration (%s)", input.cityState().trim())
        );

        // Age 15+ years
        boolean age15Plus = ageMonths >= 180;
        BigDecimal agePct = age15Plus ? config.age15PlusPercent() : ZERO;
        rawAdjustmentPercent = rawAdjustmentPercent.add(agePct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Age 15+ years", agePct,
                age15Plus ? "15 or more years old (re-registration / fitness penalty)" : "Under 15 years old"
        );

        // City tier
        BigDecimal cityPct = config.cityTierPercent().getOrDefault(input.cityTier(), ZERO);
        rawAdjustmentPercent = rawAdjustmentPercent.add(cityPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "City tier", cityPct,
                "Tier-" + input.cityTier() + " city demand adjustment"
        );

        // Brand
        BigDecimal brandPct = resolveBrandPercent(input.brand());
        rawAdjustmentPercent = rawAdjustmentPercent.add(brandPct);
        runningTotal = addAdjustmentLine(
                breakdown, runningTotal, baseA,
                "Brand demand", brandPct,
                brandPct.compareTo(ZERO) == 0
                        ? "Neutral resale demand for " + input.brand()
                        : input.brand() + " resale demand adjustment"
        );

        // 3. Clamp sum S to [minAdjustmentPercent, maxAdjustmentPercent]
        BigDecimal clampedPercent = rawAdjustmentPercent;
        if (clampedPercent.compareTo(config.minAdjustmentPercent()) < 0) {
            clampedPercent = config.minAdjustmentPercent();
        } else if (clampedPercent.compareTo(config.maxAdjustmentPercent()) > 0) {
            clampedPercent = config.maxAdjustmentPercent();
        }

        if (clampedPercent.compareTo(rawAdjustmentPercent) != 0) {
            BigDecimal capDeltaPct = clampedPercent.subtract(rawAdjustmentPercent);
            runningTotal = addAdjustmentLine(
                    breakdown, runningTotal, baseA,
                    "Adjustment cap", capDeltaPct,
                    String.format("Total adjustments (%s%%) clamped to %s%%",
                            formatPercent(rawAdjustmentPercent), formatPercent(clampedPercent))
            );
        }

        // 4. Unrounded value V = max(A * (1 + S/100), minValueFloorFraction * P)
        BigDecimal adjustedValue = baseA.multiply(ONE.add(clampedPercent.divide(HUNDRED, CALC_SCALE, RoundingMode.HALF_UP)))
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal minFloor = price.multiply(config.minValueFloorFraction())
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);

        BigDecimal unroundedValue;
        if (adjustedValue.compareTo(minFloor) < 0) {
            unroundedValue = minFloor;
            BigDecimal floorDelta = minFloor.subtract(runningTotal);
            runningTotal = runningTotal.add(floorDelta);
            breakdown.add(new BreakdownLine(
                    "Minimum value floor",
                    ZERO,
                    floorDelta,
                    String.format("Floored at %s%% of ex-showroom price (₹%s)",
                            formatPercent(config.minValueFloorFraction().multiply(HUNDRED)), minFloor.toPlainString())
            ));
        } else {
            unroundedValue = adjustedValue;
        }

        // 5. Round market price M to nearest 500 (HALF_UP) and reconcile exact sum
        BigDecimal marketPrice = roundToIncrement(unroundedValue, config.roundingIncrement());
        BigDecimal roundingImpact = marketPrice.subtract(runningTotal);
        breakdown.add(new BreakdownLine(
                "Rounding",
                ZERO,
                roundingImpact,
                String.format("Rounded to nearest ₹%s (HALF_UP) and reconciled to total",
                        config.roundingIncrement().toPlainString())
        ));

        // 6. Derived prices (each rounded to nearest 500 HALF_UP from M)
        BigDecimal buyPrice = roundToIncrement(marketPrice.multiply(config.buyMultiplier()), config.roundingIncrement());
        BigDecimal sellPrice = roundToIncrement(marketPrice.multiply(config.sellMultiplier()), config.roundingIncrement());
        BigDecimal quickSalePrice = roundToIncrement(marketPrice.multiply(config.quickSaleMultiplier()), config.roundingIncrement());

        // 7. Confidence score
        ConfidenceOutcome confidence = calculateConfidence(input, monthMissing, ageMonths, kmRatio);

        return new ValuationResult(
                config.version(),
                price,
                ageMonths,
                remainingFraction.setScale(6, RoundingMode.HALF_UP),
                baseA,
                rawAdjustmentPercent,
                clampedPercent,
                unroundedValue,
                marketPrice,
                buyPrice,
                sellPrice,
                quickSalePrice,
                buyPrice,
                sellPrice,
                confidence.score(),
                confidence.level(),
                confidence.reasons(),
                List.copyOf(breakdown)
        );
    }

    /**
     * Remaining fraction R:
     * - m <= 12: R = 0.95 - 0.10 * m / 12
     * - m > 12: start at 0.85, then compound yearly:
     *   year 2: 10%, year 3: 9%, years 4-5: 8%, year 6+: 6% (partial years pro-rated linearly).
     */
    BigDecimal calculateRemainingFraction(int ageMonths) {
        DepreciationConfig dep = config.depreciation();
        if (ageMonths <= 12) {
            BigDecimal drop = dep.year1Drop()
                    .multiply(BigDecimal.valueOf(ageMonths))
                    .divide(TWELVE, CALC_SCALE, RoundingMode.HALF_UP);
            return dep.year1StartRemaining().subtract(drop);
        }

        BigDecimal remaining = dep.year1StartRemaining().subtract(dep.year1Drop()); // 0.85
        int monthsLeft = ageMonths - 12;
        int yearNumber = 2;

        while (monthsLeft > 0) {
            int monthsInThisYear = Math.min(12, monthsLeft);
            BigDecimal rate;
            if (yearNumber == 2) {
                rate = dep.year2Rate();
            } else if (yearNumber == 3) {
                rate = dep.year3Rate();
            } else if (yearNumber == 4 || yearNumber == 5) {
                rate = dep.years4To5Rate();
            } else {
                rate = dep.year6PlusRate();
            }

            BigDecimal effectiveDrop = rate
                    .multiply(BigDecimal.valueOf(monthsInThisYear))
                    .divide(TWELVE, CALC_SCALE, RoundingMode.HALF_UP);
            remaining = remaining.multiply(ONE.subtract(effectiveDrop));

            monthsLeft -= monthsInThisYear;
            yearNumber++;
        }

        return remaining;
    }

    BigDecimal calculateKmRatio(ValuationInput input, int ageMonths) {
        int annualKm = config.annualKmByCategory().getOrDefault(input.category(), 8000);
        int effectiveAgeMonths = Math.max(ageMonths, 6);
        BigDecimal expectedKm = BigDecimal.valueOf(annualKm)
                .multiply(BigDecimal.valueOf(effectiveAgeMonths))
                .divide(TWELVE, CALC_SCALE, RoundingMode.HALF_UP);
        return BigDecimal.valueOf(input.kmDriven())
                .divide(expectedKm, CALC_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveKmPercent(BigDecimal kmRatio) {
        for (KmBand band : config.kmBands()) {
            if (kmRatio.compareTo(band.maxRatio()) <= 0) {
                return band.percent();
            }
        }
        return config.kmOverMaxPercent();
    }

    private BigDecimal resolveBrandPercent(String brand) {
        for (Map.Entry<String, BigDecimal> entry : config.brandPercent().entrySet()) {
            if (entry.getKey().equalsIgnoreCase(brand.trim())) {
                return entry.getValue();
            }
        }
        return ZERO;
    }

    private BigDecimal addAdjustmentLine(
            List<BreakdownLine> breakdown,
            BigDecimal runningTotal,
            BigDecimal baseA,
            String name,
            BigDecimal percent,
            String reason
    ) {
        BigDecimal rupeeImpact = baseA.multiply(percent)
                .divide(HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP);
        breakdown.add(new BreakdownLine(name, percent, rupeeImpact, reason));
        return runningTotal.add(rupeeImpact);
    }

    private BigDecimal roundToIncrement(BigDecimal value, BigDecimal increment) {
        return value.divide(increment, 0, RoundingMode.HALF_UP)
                .multiply(increment)
                .setScale(0, RoundingMode.UNNECESSARY);
    }

    private ConfidenceOutcome calculateConfidence(
            ValuationInput input,
            boolean monthMissing,
            int ageMonths,
            BigDecimal kmRatio
    ) {
        ConfidenceConfig cc = config.confidence();
        int score = 100;
        List<String> reasons = new ArrayList<>();

        if (input.serviceHistory() == ServiceHistory.PARTIAL) {
            score -= cc.servicePartialPenalty();
            reasons.add("Partial service history (-" + cc.servicePartialPenalty() + ")");
        } else if (input.serviceHistory() == ServiceHistory.NONE) {
            score -= cc.serviceNonePenalty();
            reasons.add("No service history (-" + cc.serviceNonePenalty() + ")");
        }

        if (input.accidentHistory() == AccidentHistory.UNKNOWN) {
            score -= cc.accidentUnknownPenalty();
            reasons.add("Accident history unknown (-" + cc.accidentUnknownPenalty() + ")");
        }

        if (!input.rcAvailable()) {
            score -= cc.noRcPenalty();
            reasons.add("RC not available (-" + cc.noRcPenalty() + ")");
        }

        if (input.owners() >= 3) {
            score -= cc.threePlusOwnersPenalty();
            reasons.add("3+ previous owners (-" + cc.threePlusOwnersPenalty() + ")");
        }

        if (monthMissing) {
            score -= cc.monthMissingPenalty();
            reasons.add("Registration month omitted, defaulted to June (-" + cc.monthMissingPenalty() + ")");
        }

        if (ageMonths > 120) {
            score -= cc.ageOver10YearsPenalty();
            reasons.add("Bike is over 10 years old (-" + cc.ageOver10YearsPenalty() + ")");
        }

        if (kmRatio.compareTo(cc.kmOutlierMinRatio()) < 0 || kmRatio.compareTo(cc.kmOutlierMaxRatio()) > 0) {
            score -= cc.kmOutlierPenalty();
            reasons.add("Unusual mileage ratio " + kmRatio.setScale(2, RoundingMode.HALF_UP)
                    + "× (-" + cc.kmOutlierPenalty() + ")");
        }

        if (input.modified()) {
            score -= cc.modifiedPenalty();
            reasons.add("Bike is modified (-" + cc.modifiedPenalty() + ")");
        }

        score = Math.max(0, Math.min(100, score));

        ConfidenceLevel level;
        if (score >= cc.highThreshold()) {
            level = ConfidenceLevel.HIGH;
        } else if (score >= cc.mediumThreshold()) {
            level = ConfidenceLevel.MEDIUM;
        } else {
            level = ConfidenceLevel.LOW;
        }

        return new ConfidenceOutcome(score, level, List.copyOf(reasons));
    }

    private void validate(ValuationInput input) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (input == null) {
            errors.put("input", "Valuation input is required");
            throw new InvalidValuationInputException(errors);
        }

        LocalDate today = LocalDate.now(clock);
        YearMonth currentYm = YearMonth.from(today);

        if (input.brand() == null || input.brand().isBlank()) {
            errors.put("brand", "Brand is required");
        }
        if (input.category() == null) {
            errors.put("category", "Bike category is required");
        }
        if (input.exShowroomPrice() == null || input.exShowroomPrice().compareTo(ZERO) <= 0) {
            errors.put("exShowroomPrice", "Ex-showroom price must be greater than 0");
        }

        if (input.registrationYear() < MIN_REGISTRATION_YEAR || input.registrationYear() > today.getYear()) {
            errors.put("registrationYear",
                    "Registration year must be between " + MIN_REGISTRATION_YEAR + " and " + today.getYear());
        } else if (input.registrationMonth() != null && (input.registrationMonth() < 1 || input.registrationMonth() > 12)) {
            errors.put("registrationMonth", "Registration month must be between 1 and 12");
        } else {
            int monthToCheck = input.registrationMonth() != null ? input.registrationMonth() : DEFAULT_REGISTRATION_MONTH;
            if (YearMonth.of(input.registrationYear(), monthToCheck).isAfter(currentYm)) {
                errors.put("registrationMonth", "Registration date cannot be in the future");
            }
        }

        if (input.kmDriven() < 0 || input.kmDriven() > MAX_KM_DRIVEN) {
            errors.put("kmDriven", "Kilometers driven must be between 0 and " + MAX_KM_DRIVEN);
        }
        if (input.owners() < 1) {
            errors.put("owners", "Owners must be at least 1");
        }
        if (input.engineCondition() == null) {
            errors.put("engineCondition", "Engine condition is required");
        }
        if (input.exteriorCondition() == null) {
            errors.put("exteriorCondition", "Exterior condition is required");
        }
        if (input.tyreCondition() == null) {
            errors.put("tyreCondition", "Tyre condition is required");
        }
        if (input.batteryCondition() == null) {
            errors.put("batteryCondition", "Battery condition is required");
        }
        if (input.serviceHistory() == null) {
            errors.put("serviceHistory", "Service history is required");
        }
        if (input.accidentHistory() == null) {
            errors.put("accidentHistory", "Accident history is required");
        }
        if (input.insuranceStatus() == null) {
            errors.put("insuranceStatus", "Insurance status is required");
        }
        if (input.usageType() == null) {
            errors.put("usageType", "Usage type is required");
        }
        if (input.cityTier() < 1 || input.cityTier() > 3) {
            errors.put("cityTier", "City tier must be 1, 2, or 3");
        }
        if (input.cityState() == null || input.cityState().isBlank()) {
            errors.put("cityState", "City state is required");
        }

        if (!errors.isEmpty()) {
            throw new InvalidValuationInputException(errors);
        }
    }

    private int monthsBetween(YearMonth start, YearMonth end) {
        return (end.getYear() - start.getYear()) * 12 + (end.getMonthValue() - start.getMonthValue());
    }

    private String formatPercent(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private record ConfidenceOutcome(int score, ConfidenceLevel level, List<String> reasons) {
    }
}
