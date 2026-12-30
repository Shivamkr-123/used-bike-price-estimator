package com.bikevalue.pricing.model;

import java.math.BigDecimal;

/**
 * Pure input record for the BikeValue pricing engine.
 * registrationMonth is optional (null defaults to June = 6).
 */
public record ValuationInput(
        String brand,
        BikeCategory category,
        BigDecimal exShowroomPrice,
        int registrationYear,
        Integer registrationMonth,
        int kmDriven,
        int owners,
        ConditionGrade engineCondition,
        ConditionGrade exteriorCondition,
        TyreCondition tyreCondition,
        BatteryCondition batteryCondition,
        ServiceHistory serviceHistory,
        AccidentHistory accidentHistory,
        InsuranceStatus insuranceStatus,
        UsageType usageType,
        boolean modified,
        boolean rcAvailable,
        boolean loanWithoutNoc,
        int cityTier,
        String cityState,
        String registrationState
) {
}
