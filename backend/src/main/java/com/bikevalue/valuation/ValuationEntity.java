package com.bikevalue.valuation;

import com.bikevalue.pricing.model.ConfidenceLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "valuations")
public class ValuationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "variant_id", nullable = false)
    private Long variantId;

    @Column(nullable = false, length = 80)
    private String brand;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(nullable = false, length = 120)
    private String variant;

    @Column(name = "pricing_version", nullable = false, length = 20)
    private String pricingVersion;

    @Column(name = "ex_showroom_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal exShowroomPrice;

    @Column(name = "depreciated_base_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal depreciatedBasePrice;

    @Column(name = "market_price", nullable = false, precision = 12, scale = 0)
    private BigDecimal marketPrice;

    @Column(name = "buy_price", nullable = false, precision = 12, scale = 0)
    private BigDecimal buyPrice;

    @Column(name = "sell_price", nullable = false, precision = 12, scale = 0)
    private BigDecimal sellPrice;

    @Column(name = "quick_sale_price", nullable = false, precision = 12, scale = 0)
    private BigDecimal quickSalePrice;

    @Column(name = "confidence_score", nullable = false)
    private int confidenceScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "confidence_level", nullable = false, length = 10)
    private ConfidenceLevel confidenceLevel;

    @Column(name = "inputs_json", nullable = false, columnDefinition = "TEXT")
    private String inputsJson;

    @Column(name = "breakdown_json", nullable = false, columnDefinition = "TEXT")
    private String breakdownJson;

    @Column(name = "confidence_reasons_json", nullable = false, columnDefinition = "TEXT")
    private String confidenceReasonsJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ValuationEntity() {
    }

    public ValuationEntity(
            Long userId,
            Long variantId,
            String brand,
            String model,
            String variant,
            String pricingVersion,
            BigDecimal exShowroomPrice,
            BigDecimal depreciatedBasePrice,
            BigDecimal marketPrice,
            BigDecimal buyPrice,
            BigDecimal sellPrice,
            BigDecimal quickSalePrice,
            int confidenceScore,
            ConfidenceLevel confidenceLevel,
            String inputsJson,
            String breakdownJson,
            String confidenceReasonsJson,
            Instant createdAt
    ) {
        this.userId = userId;
        this.variantId = variantId;
        this.brand = brand;
        this.model = model;
        this.variant = variant;
        this.pricingVersion = pricingVersion;
        this.exShowroomPrice = exShowroomPrice;
        this.depreciatedBasePrice = depreciatedBasePrice;
        this.marketPrice = marketPrice;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.quickSalePrice = quickSalePrice;
        this.confidenceScore = confidenceScore;
        this.confidenceLevel = confidenceLevel;
        this.inputsJson = inputsJson;
        this.breakdownJson = breakdownJson;
        this.confidenceReasonsJson = confidenceReasonsJson;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getVariantId() {
        return variantId;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public String getVariant() {
        return variant;
    }

    public String getPricingVersion() {
        return pricingVersion;
    }

    public BigDecimal getExShowroomPrice() {
        return exShowroomPrice;
    }

    public BigDecimal getDepreciatedBasePrice() {
        return depreciatedBasePrice;
    }

    public BigDecimal getMarketPrice() {
        return marketPrice;
    }

    public BigDecimal getBuyPrice() {
        return buyPrice;
    }

    public BigDecimal getSellPrice() {
        return sellPrice;
    }

    public BigDecimal getQuickSalePrice() {
        return quickSalePrice;
    }

    public int getConfidenceScore() {
        return confidenceScore;
    }

    public ConfidenceLevel getConfidenceLevel() {
        return confidenceLevel;
    }

    public String getInputsJson() {
        return inputsJson;
    }

    public String getBreakdownJson() {
        return breakdownJson;
    }

    public String getConfidenceReasonsJson() {
        return confidenceReasonsJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
