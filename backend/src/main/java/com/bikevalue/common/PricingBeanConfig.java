package com.bikevalue.common;

import com.bikevalue.pricing.PricingEngine;
import com.bikevalue.pricing.config.PricingConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class PricingBeanConfig {

    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    public PricingConfig pricingConfig() {
        return PricingConfig.defaultConfig();
    }

    @Bean
    public PricingEngine pricingEngine(PricingConfig pricingConfig, Clock clock) {
        return new PricingEngine(pricingConfig, clock);
    }
}
