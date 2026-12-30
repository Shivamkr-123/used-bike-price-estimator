package com.bikevalue.catalog;

import com.bikevalue.pricing.model.BikeCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "bike_variants")
public class BikeVariantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String brand;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(nullable = false, length = 120)
    private String variant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BikeCategory category;

    @Column(name = "engine_cc", nullable = false)
    private int engineCc;

    @Column(name = "ex_showroom_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal exShowroomPrice;

    @Column(name = "price_label", nullable = false, length = 40)
    private String priceLabel;

    @Column(name = "launch_year", nullable = false)
    private int launchYear;

    @Column(nullable = false)
    private boolean active;

    protected BikeVariantEntity() {
    }

    public Long getId() {
        return id;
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

    public BikeCategory getCategory() {
        return category;
    }

    public int getEngineCc() {
        return engineCc;
    }

    public BigDecimal getExShowroomPrice() {
        return exShowroomPrice;
    }

    public String getPriceLabel() {
        return priceLabel;
    }

    public int getLaunchYear() {
        return launchYear;
    }

    public boolean isActive() {
        return active;
    }
}
