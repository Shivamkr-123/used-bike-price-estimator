package com.bikevalue.pricing.model;

import java.math.BigDecimal;

public record BreakdownLine(
        String name,
        BigDecimal percent,
        BigDecimal rupeeImpact,
        String reason
) {
}
