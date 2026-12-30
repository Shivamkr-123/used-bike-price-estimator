package com.bikevalue.catalog;

import com.bikevalue.pricing.config.PricingConfig;
import com.bikevalue.pricing.model.BikeCategory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final BikeVariantRepository variantRepository;
    private final CityRepository cityRepository;
    private final PricingConfig pricingConfig;

    public CatalogController(
            BikeVariantRepository variantRepository,
            CityRepository cityRepository,
            PricingConfig pricingConfig
    ) {
        this.variantRepository = variantRepository;
        this.cityRepository = cityRepository;
        this.pricingConfig = pricingConfig;
    }

    @GetMapping("/catalog")
    public CatalogResponse getCatalog() {
        List<BikeVariantEntity> rows = variantRepository.findByActiveTrueOrderByBrandAscModelAscVariantAsc();

        Map<String, Map<String, List<VariantDto>>> grouped = new LinkedHashMap<>();
        for (BikeVariantEntity v : rows) {
            grouped.computeIfAbsent(v.getBrand(), k -> new LinkedHashMap<>())
                    .computeIfAbsent(v.getModel(), k -> new ArrayList<>())
                    .add(new VariantDto(
                            v.getId(),
                            v.getVariant(),
                            v.getCategory(),
                            v.getEngineCc(),
                            v.getExShowroomPrice(),
                            v.getPriceLabel(),
                            v.getLaunchYear()
                    ));
        }

        List<BrandDto> brands = grouped.entrySet().stream()
                .map(be -> new BrandDto(
                        be.getKey(),
                        be.getValue().entrySet().stream()
                                .map(me -> new ModelDto(me.getKey(), me.getValue()))
                                .toList()
                ))
                .toList();

        return new CatalogResponse("illustrative", brands);
    }

    @GetMapping("/cities")
    public List<CityDto> getCities() {
        return cityRepository.findAllByOrderByTierAscNameAsc().stream()
                .map(c -> new CityDto(c.getId(), c.getName(), c.getState(), c.getTier()))
                .toList();
    }

    @GetMapping("/pricing/config")
    public PricingConfig getPricingConfig() {
        return pricingConfig;
    }

    public record CatalogResponse(String priceNote, List<BrandDto> brands) {
    }

    public record BrandDto(String brand, List<ModelDto> models) {
    }

    public record ModelDto(String model, List<VariantDto> variants) {
    }

    public record VariantDto(
            Long id,
            String variant,
            BikeCategory category,
            int engineCc,
            BigDecimal exShowroomPrice,
            String priceLabel,
            int launchYear
    ) {
    }

    public record CityDto(Long id, String name, String state, int tier) {
    }
}
