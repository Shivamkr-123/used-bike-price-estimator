package com.bikevalue.valuation;

import com.bikevalue.pricing.model.AccidentHistory;
import com.bikevalue.pricing.model.BatteryCondition;
import com.bikevalue.pricing.model.BreakdownLine;
import com.bikevalue.pricing.model.ConditionGrade;
import com.bikevalue.pricing.model.ConfidenceLevel;
import com.bikevalue.pricing.model.InsuranceStatus;
import com.bikevalue.pricing.model.ServiceHistory;
import com.bikevalue.pricing.model.TyreCondition;
import com.bikevalue.pricing.model.UsageType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ValuationDtos {

    private ValuationDtos() {
    }

    public record CreateValuationRequest(
            @NotNull(message = "Bike variant is required")
            Long variantId,

            @NotNull(message = "Registration year is required")
            @Min(value = 1990, message = "Registration year must be 1990 or later")
            Integer registrationYear,

            @Min(value = 1, message = "Registration month must be between 1 and 12")
            @Max(value = 12, message = "Registration month must be between 1 and 12")
            Integer registrationMonth,

            @NotNull(message = "Kilometers driven is required")
            @Min(value = 0, message = "Kilometers driven cannot be negative")
            @Max(value = 500_000, message = "Kilometers driven cannot exceed 500,000")
            Integer kmDriven,

            @NotNull(message = "Number of owners is required")
            @Min(value = 1, message = "Owners must be at least 1")
            Integer owners,

            @NotNull(message = "Engine condition is required")
            ConditionGrade engineCondition,

            @NotNull(message = "Exterior condition is required")
            ConditionGrade exteriorCondition,

            @NotNull(message = "Tyre condition is required")
            TyreCondition tyreCondition,

            @NotNull(message = "Battery condition is required")
            BatteryCondition batteryCondition,

            @NotNull(message = "Service history is required")
            ServiceHistory serviceHistory,

            @NotNull(message = "Accident history is required")
            AccidentHistory accidentHistory,

            @NotNull(message = "Insurance status is required")
            InsuranceStatus insuranceStatus,

            @NotNull(message = "Usage type is required")
            UsageType usageType,

            Boolean modified,
            Boolean rcAvailable,
            Boolean loanWithoutNoc,

            @NotNull(message = "City is required")
            Long cityId,

            String registrationState
    ) {
    }

    public record ValuationSummaryResponse(
            Long id,
            Long variantId,
            String brand,
            String model,
            String variant,
            String pricingVersion,
            BigDecimal marketPrice,
            BigDecimal buyPrice,
            BigDecimal sellPrice,
            BigDecimal quickSalePrice,
            int confidenceScore,
            ConfidenceLevel confidenceLevel,
            Instant createdAt
    ) {
    }

    public record ValuationDetailResponse(
            Long id,
            Long variantId,
            String brand,
            String model,
            String variant,
            String priceLabel,
            String pricingVersion,
            BigDecimal exShowroomPrice,
            BigDecimal depreciatedBasePrice,
            BigDecimal marketPrice,
            BigDecimal buyPrice,
            BigDecimal sellPrice,
            BigDecimal quickSalePrice,
            BigDecimal negotiationRangeMin,
            BigDecimal negotiationRangeMax,
            int confidenceScore,
            ConfidenceLevel confidenceLevel,
            List<String> confidenceReasons,
            List<BreakdownLine> breakdown,
            InputsSnapshot inputs,
            Instant createdAt
    ) {
    }

    public record InputsSnapshot(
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
            Boolean modified,
            Boolean rcAvailable,
            Boolean loanWithoutNoc,
            String cityName,
            String cityState,
            int cityTier,
            String registrationState
    ) {
    }
}
