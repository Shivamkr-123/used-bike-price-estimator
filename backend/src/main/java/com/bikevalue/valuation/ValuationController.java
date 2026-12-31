package com.bikevalue.valuation;

import com.bikevalue.auth.AuthenticatedUser;
import com.bikevalue.valuation.ValuationDtos.CreateValuationRequest;
import com.bikevalue.valuation.ValuationDtos.ValuationDetailResponse;
import com.bikevalue.valuation.ValuationDtos.ValuationSummaryResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/valuations")
public class ValuationController {

    private final ValuationService valuationService;

    public ValuationController(ValuationService valuationService) {
        this.valuationService = valuationService;
    }

    @PostMapping("/estimate")
    public ResponseEntity<ValuationDetailResponse> estimateGuest(
            @Valid @RequestBody CreateValuationRequest request
    ) {
        return ResponseEntity.ok(valuationService.estimateGuest(request));
    }

    @PostMapping
    public ResponseEntity<ValuationDetailResponse> create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateValuationRequest request
    ) {
        ValuationDetailResponse response = valuationService.createValuation(user.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public List<ValuationSummaryResponse> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return valuationService.listForUser(user.userId());
    }

    @GetMapping("/{id}")
    public ValuationDetailResponse getById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id
    ) {
        return valuationService.getForUser(user.userId(), id);
    }
}
