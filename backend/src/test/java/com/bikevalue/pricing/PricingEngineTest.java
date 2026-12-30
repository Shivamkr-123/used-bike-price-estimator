package com.bikevalue.pricing;

import com.bikevalue.pricing.config.InvalidValuationInputException;
import com.bikevalue.pricing.config.PricingConfig;
import com.bikevalue.pricing.model.AccidentHistory;
import com.bikevalue.pricing.model.BatteryCondition;
import com.bikevalue.pricing.model.BikeCategory;
import com.bikevalue.pricing.model.BreakdownLine;
import com.bikevalue.pricing.model.ConditionGrade;
import com.bikevalue.pricing.model.ConfidenceLevel;
import com.bikevalue.pricing.model.InsuranceStatus;
import com.bikevalue.pricing.model.ServiceHistory;
import com.bikevalue.pricing.model.TyreCondition;
import com.bikevalue.pricing.model.UsageType;
import com.bikevalue.pricing.model.ValuationInput;
import com.bikevalue.pricing.model.ValuationResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PricingEngineTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-06-15T00:00:00Z"),
            ZoneOffset.UTC
    );

    private final PricingEngine engine = new PricingEngine(PricingConfig.defaultConfig(), FIXED_CLOCK);

    private static void assertBdEquals(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "Expected " + expected + " but was " + actual);
    }

    private static void assertBreakdownReconciles(ValuationResult result) {
        BigDecimal sum = result.breakdown().stream()
                .map(BreakdownLine::rupeeImpact)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = result.exShowroomPrice().add(sum);
        assertEquals(0, result.marketPrice().compareTo(total),
                () -> "Breakdown did not reconcile: P(" + result.exShowroomPrice()
                        + ") + lines(" + sum + ") = " + total
                        + " != M(" + result.marketPrice() + ")");
    }

    @Test
    void goldenTest1_averageUsedCommuter() {
        ValuationInput input = new ValuationInput(
                "Hero",
                BikeCategory.COMMUTER,
                new BigDecimal("80000"),
                2023,
                6,
                40000,
                2,
                ConditionGrade.GOOD,
                ConditionGrade.GOOD,
                TyreCondition.GOOD,
                BatteryCondition.AVERAGE,
                ServiceHistory.PARTIAL,
                AccidentHistory.NONE,
                InsuranceStatus.VALID,
                UsageType.PERSONAL,
                false,
                true,
                false,
                2,
                "Karnataka",
                "Karnataka"
        );

        ValuationResult result = engine.calculate(input);

        assertEquals(36, result.ageMonths());
        assertBdEquals("55692.00", result.depreciatedBasePrice());
        assertBdEquals("-5", result.clampedAdjustmentPercent());
        assertBdEquals("53000", result.marketPrice());
        assertBdEquals("49500", result.buyPrice());
        assertBdEquals("55500", result.sellPrice());
        assertBdEquals("47500", result.quickSalePrice());
        assertBdEquals("49500", result.negotiationRangeMin());
        assertBdEquals("55500", result.negotiationRangeMax());
        assertEquals(92, result.confidenceScore());
        assertEquals(ConfidenceLevel.HIGH, result.confidenceLevel());
        assertBreakdownReconciles(result);
    }

    @Test
    void goldenTest2_heavilyWornBikeHitsNegativeCap() {
        ValuationInput input = new ValuationInput(
                "Hero",
                BikeCategory.COMMUTER,
                new BigDecimal("80000"),
                2023,
                6,
                60000,
                4,
                ConditionGrade.POOR,
                ConditionGrade.POOR,
                TyreCondition.REPLACE,
                BatteryCondition.REPLACE,
                ServiceHistory.NONE,
                AccidentHistory.MAJOR,
                InsuranceStatus.EXPIRED,
                UsageType.COMMERCIAL,
                true,
                true,
                false,
                3,
                "Karnataka",
                "Karnataka"
        );

        ValuationResult result = engine.calculate(input);

        assertEquals(36, result.ageMonths());
        assertBdEquals("55692.00", result.depreciatedBasePrice());
        assertBdEquals("-90", result.rawAdjustmentPercent());
        assertBdEquals("-40", result.clampedAdjustmentPercent());
        assertBdEquals("33500", result.marketPrice());
        assertBdEquals("31000", result.buyPrice());
        assertBdEquals("35000", result.sellPrice());
        assertBdEquals("30000", result.quickSalePrice());
        assertEquals(70, result.confidenceScore());
        assertEquals(ConfidenceLevel.MEDIUM, result.confidenceLevel());
        assertTrue(result.breakdown().stream().anyMatch(l -> l.name().equals("Adjustment cap")));
        assertBreakdownReconciles(result);
    }

    @Test
    void positiveCap_clampsAtPlus12() {
        ValuationInput input = new ValuationInput(
                "Royal Enfield",
                BikeCategory.CRUISER,
                new BigDecimal("200000"),
                2024,
                6,
                5000, // ratio ~ 5000 / 14000 = 0.36 -> +5
                1,    // 0
                ConditionGrade.EXCELLENT, // +5
                ConditionGrade.EXCELLENT, // +2
                TyreCondition.NEW,        // +2
                BatteryCondition.GOOD,    // +1
                ServiceHistory.COMPLETE,  // +3
                AccidentHistory.NONE,     // 0
                InsuranceStatus.VALID,    // +1
                UsageType.PERSONAL,       // 0
                false,
                true,
                false,
                1,                        // +2
                "Maharashtra",
                "Maharashtra"
        ); // brand Royal Enfield +3 -> raw total = +24, clamped to +12

        ValuationResult result = engine.calculate(input);

        assertBdEquals("24", result.rawAdjustmentPercent());
        assertBdEquals("12", result.clampedAdjustmentPercent());
        assertTrue(result.breakdown().stream().anyMatch(l -> l.name().equals("Adjustment cap")));
        assertBreakdownReconciles(result);
    }

    @Test
    void minimumValueFloor_appliesWhenVeryOldAndNegativeCap() {
        ValuationInput input = new ValuationInput(
                "Bajaj",
                BikeCategory.COMMUTER,
                new BigDecimal("100000"),
                1995,
                6,
                250000,
                4,
                ConditionGrade.POOR,
                ConditionGrade.POOR,
                TyreCondition.REPLACE,
                BatteryCondition.REPLACE,
                ServiceHistory.NONE,
                AccidentHistory.MAJOR,
                InsuranceStatus.EXPIRED,
                UsageType.COMMERCIAL,
                true,
                false,
                true,
                3,
                "Tamil Nadu",
                "Kerala"
        );

        ValuationResult result = engine.calculate(input);

        // Depreciated A floored at 15% of P = 15,000
        assertBdEquals("15000.00", result.depreciatedBasePrice());
        // With -40% cap, 15,000 * 0.60 = 9,000 < 10% floor (10,000) -> V = 10,000
        assertBdEquals("10000.00", result.unroundedValue());
        assertBdEquals("10000", result.marketPrice());
        assertTrue(result.breakdown().stream().anyMatch(l -> l.name().equals("Minimum value floor")));
        assertBreakdownReconciles(result);
    }

    @ParameterizedTest
    @CsvSource({
            "0,  0.950000",
            "6,  0.900000",
            "12, 0.850000",
            "18, 0.807500",
            "24, 0.765000",
            "36, 0.696150",
            "48, 0.640458",
            "60, 0.589221",
            "72, 0.553868"
    })
    void depreciationCurve_exactBoundariesAndPartialYears(int ageMonths, String expectedR) {
        BigDecimal actual = engine.calculateRemainingFraction(ageMonths);
        assertEquals(0, new BigDecimal(expectedR).compareTo(
                actual.setScale(6, java.math.RoundingMode.HALF_UP)),
                () -> "For ageMonths=" + ageMonths + " expected R=" + expectedR + " got " + actual);
    }

    @ParameterizedTest
    @CsvSource({
            "4500,  5",   // 4500 / 9000 = 0.50 -> +5
            "7200,  2",   // 0.80 -> +2
            "10800, 0",   // 1.20 -> 0
            "13500, -5",  // 1.50 -> -5
            "18000, -10", // 2.00 -> -10
            "18001, -15"  // >2.0 -> -15
    })
    void kmBandBoundaries_exactThresholds(int kmDriven, String expectedPct) {
        ValuationInput input = new ValuationInput(
                "Bajaj",
                BikeCategory.COMMUTER, // 9000/yr, age 12 months => expected 9000 km
                new BigDecimal("100000"),
                2025,
                6,
                kmDriven,
                1,
                ConditionGrade.EXCELLENT,
                ConditionGrade.EXCELLENT,
                TyreCondition.NEW,
                BatteryCondition.GOOD,
                ServiceHistory.COMPLETE,
                AccidentHistory.NONE,
                InsuranceStatus.VALID,
                UsageType.PERSONAL,
                false,
                true,
                false,
                2,
                "Karnataka",
                "Karnataka"
        );

        ValuationResult result = engine.calculate(input);
        BreakdownLine kmLine = result.breakdown().stream()
                .filter(l -> l.name().equals("KM driven"))
                .findFirst()
                .orElseThrow();
        assertBdEquals(expectedPct, kmLine.percent());
        assertBreakdownReconciles(result);
    }

    @Test
    void confidencePenalties_lowWhenMultipleRedFlags() {
        ValuationInput input = new ValuationInput(
                "KTM",
                BikeCategory.SPORTS,
                new BigDecimal("250000"),
                2015,
                null,   // month missing: -5 (age = 11 yrs > 10 -> -15)
                10000,  // expected ~77000, ratio ~0.13 < 0.2 -> -20
                3,      // 3+ owners -> -10
                ConditionGrade.AVERAGE,
                ConditionGrade.AVERAGE,
                TyreCondition.GOOD,
                BatteryCondition.GOOD,
                ServiceHistory.NONE,       // -15
                AccidentHistory.UNKNOWN,   // -15
                InsuranceStatus.VALID,
                UsageType.PERSONAL,
                true,                      // -5
                false,                     // no RC -> -25
                false,
                2,
                "Delhi",
                "Haryana"
        );

        ValuationResult result = engine.calculate(input);
        // 100 - 5 - 15 - 20 - 10 - 15 - 15 - 5 - 25 = -10, clamped to 0
        assertEquals(0, result.confidenceScore());
        assertEquals(ConfidenceLevel.LOW, result.confidenceLevel());
        assertTrue(result.confidenceReasons().size() >= 6);
        assertBreakdownReconciles(result);
    }

    @Test
    void brandAndLegalAdjustments_areAppliedIndividually() {
        ValuationInput input = new ValuationInput(
                "KTM",
                BikeCategory.SPORTS,
                new BigDecimal("200000"),
                2024,
                6,
                14000,
                1,
                ConditionGrade.GOOD,
                ConditionGrade.GOOD,
                TyreCondition.GOOD,
                BatteryCondition.GOOD,
                ServiceHistory.COMPLETE,
                AccidentHistory.NONE,
                InsuranceStatus.VALID,
                UsageType.PERSONAL,
                false,
                false, // -10
                true,  // -3
                2,
                "Karnataka",
                "Tamil Nadu" // -4
        );

        ValuationResult result = engine.calculate(input);
        assertBdEquals("-2", linePercent(result, "Brand demand"));
        assertBdEquals("-10", linePercent(result, "RC availability"));
        assertBdEquals("-3", linePercent(result, "Loan / NOC"));
        assertBdEquals("-4", linePercent(result, "Registration state"));
        assertBreakdownReconciles(result);
    }

    @Test
    void invalidInputs_throwFieldErrors() {
        ValuationInput invalid = new ValuationInput(
                "",
                BikeCategory.COMMUTER,
                BigDecimal.ZERO,
                1985,
                13,
                600_000,
                0,
                null,
                ConditionGrade.GOOD,
                TyreCondition.GOOD,
                BatteryCondition.GOOD,
                ServiceHistory.COMPLETE,
                AccidentHistory.NONE,
                InsuranceStatus.VALID,
                UsageType.PERSONAL,
                false,
                true,
                false,
                4,
                "",
                ""
        );

        InvalidValuationInputException ex = assertThrows(
                InvalidValuationInputException.class,
                () -> engine.calculate(invalid)
        );
        assertTrue(ex.getFieldErrors().containsKey("brand"));
        assertTrue(ex.getFieldErrors().containsKey("exShowroomPrice"));
        assertTrue(ex.getFieldErrors().containsKey("registrationYear"));
        assertTrue(ex.getFieldErrors().containsKey("kmDriven"));
        assertTrue(ex.getFieldErrors().containsKey("owners"));
        assertTrue(ex.getFieldErrors().containsKey("engineCondition"));
        assertTrue(ex.getFieldErrors().containsKey("cityTier"));
        assertTrue(ex.getFieldErrors().containsKey("cityState"));
    }

    @Test
    void futureRegistrationDate_isRejected() {
        ValuationInput future = new ValuationInput(
                "Honda",
                BikeCategory.COMMUTER,
                new BigDecimal("95000"),
                2026,
                8, // clock is 2026-06-15
                100,
                1,
                ConditionGrade.EXCELLENT,
                ConditionGrade.EXCELLENT,
                TyreCondition.NEW,
                BatteryCondition.GOOD,
                ServiceHistory.COMPLETE,
                AccidentHistory.NONE,
                InsuranceStatus.VALID,
                UsageType.PERSONAL,
                false,
                true,
                false,
                1,
                "Maharashtra",
                "Maharashtra"
        );

        InvalidValuationInputException ex = assertThrows(
                InvalidValuationInputException.class,
                () -> engine.calculate(future)
        );
        assertTrue(ex.getFieldErrors().containsKey("registrationMonth"));
    }

    private static BigDecimal linePercent(ValuationResult result, String name) {
        return result.breakdown().stream()
                .filter(l -> l.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing line: " + name))
                .percent();
    }
}
