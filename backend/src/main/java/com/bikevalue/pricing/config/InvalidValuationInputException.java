package com.bikevalue.pricing.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thrown when ValuationInput fails domain validation.
 * Carries per-field error messages so the API layer can return RFC 9457 ProblemDetail.
 */
public class InvalidValuationInputException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public InvalidValuationInputException(Map<String, String> fieldErrors) {
        super("Invalid valuation input: " + fieldErrors);
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
