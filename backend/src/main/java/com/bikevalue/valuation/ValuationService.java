package com.bikevalue.valuation;

import com.bikevalue.catalog.BikeVariantEntity;
import com.bikevalue.catalog.BikeVariantRepository;
import com.bikevalue.catalog.CityEntity;
import com.bikevalue.catalog.CityRepository;
import com.bikevalue.pricing.PricingEngine;
import com.bikevalue.pricing.config.InvalidValuationInputException;
import com.bikevalue.pricing.model.BreakdownLine;
import com.bikevalue.pricing.model.ValuationInput;
import com.bikevalue.pricing.model.ValuationResult;
import com.bikevalue.valuation.ValuationDtos.CreateValuationRequest;
import com.bikevalue.valuation.ValuationDtos.InputsSnapshot;
import com.bikevalue.valuation.ValuationDtos.ValuationDetailResponse;
import com.bikevalue.valuation.ValuationDtos.ValuationSummaryResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class ValuationService {

    private final BikeVariantRepository variantRepository;
    private final CityRepository cityRepository;
    private final ValuationRepository valuationRepository;
    private final PricingEngine pricingEngine;
    private final ObjectMapper objectMapper;

    public ValuationService(
            BikeVariantRepository variantRepository,
            CityRepository cityRepository,
            ValuationRepository valuationRepository,
            PricingEngine pricingEngine,
            ObjectMapper objectMapper
    ) {
        this.variantRepository = variantRepository;
        this.cityRepository = cityRepository;
        this.valuationRepository = valuationRepository;
        this.pricingEngine = pricingEngine;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public ValuationDetailResponse estimateGuest(CreateValuationRequest req) {
        ComputedValuation computed = compute(req);
        return new ValuationDetailResponse(
                null,
                computed.variant().getId(),
                computed.variant().getBrand(),
                computed.variant().getModel(),
                computed.variant().getVariant(),
                computed.variant().getPriceLabel(),
                computed.result().pricingVersion(),
                computed.result().exShowroomPrice(),
                computed.result().depreciatedBasePrice(),
                computed.result().marketPrice(),
                computed.result().buyPrice(),
                computed.result().sellPrice(),
                computed.result().quickSalePrice(),
                computed.result().buyPrice(),
                computed.result().sellPrice(),
                computed.result().confidenceScore(),
                computed.result().confidenceLevel(),
                computed.result().confidenceReasons(),
                computed.result().breakdown(),
                computed.inputsSnapshot(),
                Instant.now()
        );
    }

    @Transactional
    public ValuationDetailResponse createValuation(Long userId, CreateValuationRequest req) {
        ComputedValuation computed = compute(req);
        BikeVariantEntity variant = computed.variant();
        ValuationResult result = computed.result();
        InputsSnapshot inputsSnapshot = computed.inputsSnapshot();

        ValuationEntity entity = new ValuationEntity(
                userId,
                variant.getId(),
                variant.getBrand(),
                variant.getModel(),
                variant.getVariant(),
                result.pricingVersion(),
                result.exShowroomPrice(),
                result.depreciatedBasePrice(),
                result.marketPrice(),
                result.buyPrice(),
                result.sellPrice(),
                result.quickSalePrice(),
                result.confidenceScore(),
                result.confidenceLevel(),
                writeJson(inputsSnapshot),
                writeJson(result.breakdown()),
                writeJson(result.confidenceReasons()),
                Instant.now()
        );

        ValuationEntity saved = valuationRepository.save(entity);
        return new ValuationDetailResponse(
                saved.getId(),
                saved.getVariantId(),
                saved.getBrand(),
                saved.getModel(),
                saved.getVariant(),
                variant.getPriceLabel(),
                saved.getPricingVersion(),
                saved.getExShowroomPrice(),
                saved.getDepreciatedBasePrice(),
                saved.getMarketPrice(),
                saved.getBuyPrice(),
                saved.getSellPrice(),
                saved.getQuickSalePrice(),
                saved.getBuyPrice(),
                saved.getSellPrice(),
                saved.getConfidenceScore(),
                saved.getConfidenceLevel(),
                result.confidenceReasons(),
                result.breakdown(),
                inputsSnapshot,
                saved.getCreatedAt()
        );
    }

    private ComputedValuation compute(CreateValuationRequest req) {
        BikeVariantEntity variant = variantRepository.findById(req.variantId())
                .filter(BikeVariantEntity::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bike variant not found"));

        if (req.registrationYear() < variant.getLaunchYear()) {
            throw new InvalidValuationInputException(Map.of(
                    "registrationYear",
                    variant.getBrand() + " " + variant.getModel() + " (" + variant.getVariant()
                            + ") was launched in " + variant.getLaunchYear()
                            + "; registration year cannot be earlier"
            ));
        }

        CityEntity city = cityRepository.findById(req.cityId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "City not found"));

        String regState = (req.registrationState() == null || req.registrationState().isBlank())
                ? city.getState()
                : req.registrationState().trim();

        boolean modified = Boolean.TRUE.equals(req.modified());
        boolean rcAvailable = req.rcAvailable() == null || req.rcAvailable();
        boolean loanWithoutNoc = Boolean.TRUE.equals(req.loanWithoutNoc());

        ValuationInput input = new ValuationInput(
                variant.getBrand(),
                variant.getCategory(),
                variant.getExShowroomPrice(),
                req.registrationYear(),
                req.registrationMonth(),
                req.kmDriven(),
                req.owners(),
                req.engineCondition(),
                req.exteriorCondition(),
                req.tyreCondition(),
                req.batteryCondition(),
                req.serviceHistory(),
                req.accidentHistory(),
                req.insuranceStatus(),
                req.usageType(),
                modified,
                rcAvailable,
                loanWithoutNoc,
                city.getTier(),
                city.getState(),
                regState
        );

        ValuationResult result = pricingEngine.calculate(input);

        InputsSnapshot inputsSnapshot = new InputsSnapshot(
                req.registrationYear(),
                req.registrationMonth(),
                req.kmDriven(),
                req.owners(),
                req.engineCondition(),
                req.exteriorCondition(),
                req.tyreCondition(),
                req.batteryCondition(),
                req.serviceHistory(),
                req.accidentHistory(),
                req.insuranceStatus(),
                req.usageType(),
                modified,
                rcAvailable,
                loanWithoutNoc,
                city.getName(),
                city.getState(),
                city.getTier(),
                regState
        );

        return new ComputedValuation(variant, result, inputsSnapshot);
    }

    private record ComputedValuation(
            BikeVariantEntity variant,
            ValuationResult result,
            InputsSnapshot inputsSnapshot
    ) {
    }

    @Transactional(readOnly = true)
    public List<ValuationSummaryResponse> listForUser(Long userId) {
        return valuationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(v -> new ValuationSummaryResponse(
                        v.getId(),
                        v.getVariantId(),
                        v.getBrand(),
                        v.getModel(),
                        v.getVariant(),
                        v.getPricingVersion(),
                        v.getMarketPrice(),
                        v.getBuyPrice(),
                        v.getSellPrice(),
                        v.getQuickSalePrice(),
                        v.getConfidenceScore(),
                        v.getConfidenceLevel(),
                        v.getCreatedAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public ValuationDetailResponse getForUser(Long userId, Long valuationId) {
        ValuationEntity saved = valuationRepository.findByIdAndUserId(valuationId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Valuation not found"));

        String priceLabel = variantRepository.findById(saved.getVariantId())
                .map(BikeVariantEntity::getPriceLabel)
                .orElse("illustrative");

        InputsSnapshot inputs = readJson(saved.getInputsJson(), InputsSnapshot.class);
        List<BreakdownLine> breakdown = readJson(saved.getBreakdownJson(), new TypeReference<>() {
        });
        List<String> reasons = readJson(saved.getConfidenceReasonsJson(), new TypeReference<>() {
        });

        return new ValuationDetailResponse(
                saved.getId(),
                saved.getVariantId(),
                saved.getBrand(),
                saved.getModel(),
                saved.getVariant(),
                priceLabel,
                saved.getPricingVersion(),
                saved.getExShowroomPrice(),
                saved.getDepreciatedBasePrice(),
                saved.getMarketPrice(),
                saved.getBuyPrice(),
                saved.getSellPrice(),
                saved.getQuickSalePrice(),
                saved.getBuyPrice(),
                saved.getSellPrice(),
                saved.getConfidenceScore(),
                saved.getConfidenceLevel(),
                reasons,
                breakdown,
                inputs,
                saved.getCreatedAt()
        );
    }

    private String writeJson(Object value) {
        return objectMapper.writeValueAsString(value);
    }

    private <T> T readJson(String json, Class<T> type) {
        return objectMapper.readValue(json, type);
    }

    private <T> T readJson(String json, TypeReference<T> typeRef) {
        return objectMapper.readValue(json, typeRef);
    }
}
