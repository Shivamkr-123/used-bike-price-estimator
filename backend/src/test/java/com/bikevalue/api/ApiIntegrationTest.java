package com.bikevalue.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthIsPublic() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"));
    }

    @Test
    void protectedEndpointRejectsUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/valuations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void guestEstimateWorksWithoutAuth() throws Exception {
        MvcResult catalogResult = mockMvc.perform(get("/api/v1/catalog"))
                .andExpect(status().isOk())
                .andReturn();
        long variantId = objectMapper.readTree(catalogResult.getResponse().getContentAsString())
                .get("brands").get(0).get("models").get(0).get("variants").get(0).get("id").asLong();

        MvcResult citiesResult = mockMvc.perform(get("/api/v1/cities"))
                .andExpect(status().isOk())
                .andReturn();
        long cityId = objectMapper.readTree(citiesResult.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        mockMvc.perform(get("/api/v1/pricing/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("v1.0"));

        mockMvc.perform(post("/api/v1/valuations/estimate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "variantId": %d,
                                  "registrationYear": 2023,
                                  "registrationMonth": 6,
                                  "kmDriven": 25000,
                                  "owners": 1,
                                  "engineCondition": "GOOD",
                                  "exteriorCondition": "GOOD",
                                  "tyreCondition": "GOOD",
                                  "batteryCondition": "GOOD",
                                  "serviceHistory": "COMPLETE",
                                  "accidentHistory": "NONE",
                                  "insuranceStatus": "VALID",
                                  "usageType": "PERSONAL",
                                  "modified": false,
                                  "rcAvailable": true,
                                  "loanWithoutNoc": false,
                                  "cityId": %d
                                }
                                """.formatted(variantId, cityId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marketPrice").isNumber())
                .andExpect(jsonPath("$.breakdown", hasSize(greaterThanOrEqualTo(10))));
    }

    @Test
    void loginCatalogValuationsAndHistoryFlow() throws Exception {
        // 1. Bad login -> 401 ProblemDetail
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"demo@bikevalue.local\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Authentication failed"));

        // 2. Valid login -> JWT
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"demo@bikevalue.local\",\"password\":\"DemoPassword123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();
        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("token").asText();
        String authHeader = "Bearer " + token;

        // 3. Catalog returns illustrative hierarchy
        MvcResult catalogResult = mockMvc.perform(get("/api/v1/catalog")
                        .header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priceNote").value("illustrative"))
                .andExpect(jsonPath("$.brands", hasSize(greaterThanOrEqualTo(5))))
                .andReturn();
        JsonNode catalogJson = objectMapper.readTree(catalogResult.getResponse().getContentAsString());
        long variantId = catalogJson.get("brands").get(0)
                .get("models").get(0)
                .get("variants").get(0)
                .get("id").asLong();

        // 4. Cities
        MvcResult citiesResult = mockMvc.perform(get("/api/v1/cities")
                        .header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(20)))
                .andReturn();
        long cityId = objectMapper.readTree(citiesResult.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        // 5. Pricing config
        mockMvc.perform(get("/api/v1/pricing/config")
                        .header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("v1.0"));

        // 6. Invalid valuation -> 400 ProblemDetail with fieldErrors
        mockMvc.perform(post("/api/v1/valuations")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "variantId": %d,
                                  "registrationYear": 1980,
                                  "kmDriven": -5,
                                  "owners": 0,
                                  "cityId": %d
                                }
                                """.formatted(variantId, cityId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.registrationYear").exists())
                .andExpect(jsonPath("$.fieldErrors.kmDriven").exists())
                .andExpect(jsonPath("$.fieldErrors.owners").exists())
                .andExpect(jsonPath("$.fieldErrors.engineCondition").exists());

        // 6b. Pre-launch registration year -> 400 ProblemDetail with fieldErrors.registrationYear
        JsonNode firstVariant = catalogJson.get("brands").get(0)
                .get("models").get(0)
                .get("variants").get(0);
        int launchYear = firstVariant.get("launchYear").asInt();
        int preLaunchYear = Math.max(1990, launchYear - 1);
        if (launchYear > 1990) {
            mockMvc.perform(post("/api/v1/valuations")
                            .header("Authorization", authHeader)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "variantId": %d,
                                      "registrationYear": %d,
                                      "registrationMonth": 6,
                                      "kmDriven": 10000,
                                      "owners": 1,
                                      "engineCondition": "GOOD",
                                      "exteriorCondition": "GOOD",
                                      "tyreCondition": "GOOD",
                                      "batteryCondition": "GOOD",
                                      "serviceHistory": "COMPLETE",
                                      "accidentHistory": "NONE",
                                      "insuranceStatus": "VALID",
                                      "usageType": "PERSONAL",
                                      "modified": false,
                                      "rcAvailable": true,
                                      "loanWithoutNoc": false,
                                      "cityId": %d
                                    }
                                    """.formatted(variantId, preLaunchYear, cityId)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Validation failed"))
                    .andExpect(jsonPath("$.fieldErrors.registrationYear").exists());
        }

        // 7. Create valid valuation
        MvcResult createResult = mockMvc.perform(post("/api/v1/valuations")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "variantId": %d,
                                  "registrationYear": 2023,
                                  "registrationMonth": 6,
                                  "kmDriven": 25000,
                                  "owners": 1,
                                  "engineCondition": "GOOD",
                                  "exteriorCondition": "GOOD",
                                  "tyreCondition": "GOOD",
                                  "batteryCondition": "GOOD",
                                  "serviceHistory": "COMPLETE",
                                  "accidentHistory": "NONE",
                                  "insuranceStatus": "VALID",
                                  "usageType": "PERSONAL",
                                  "modified": false,
                                  "rcAvailable": true,
                                  "loanWithoutNoc": false,
                                  "cityId": %d
                                }
                                """.formatted(variantId, cityId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricingVersion").value("v1.0"))
                .andExpect(jsonPath("$.priceLabel").value("illustrative"))
                .andExpect(jsonPath("$.breakdown", hasSize(greaterThanOrEqualTo(10))))
                .andReturn();
        long valuationId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("id").asLong();

        // 8. List history contains created valuation
        mockMvc.perform(get("/api/v1/valuations")
                        .header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(valuationId));

        // 9. Get detail returns stored breakdown and inputs
        mockMvc.perform(get("/api/v1/valuations/" + valuationId)
                        .header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(valuationId))
                .andExpect(jsonPath("$.inputs.registrationYear").value(2023));

        // 10. Non-existent valuation -> 404 ProblemDetail
        mockMvc.perform(get("/api/v1/valuations/999999")
                        .header("Authorization", authHeader))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail", containsString("not found")));
    }
}
