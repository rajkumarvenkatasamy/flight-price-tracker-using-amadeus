package com.example.flight_price_tracker.config;

import com.amadeus.Amadeus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AmadeusConfig {
    @Value("${AMADEUS_API_KEY}")
    private String clientId;

    @Value("${AMADEUS_API_SECRET}")
    private String clientSecret;

    @Bean
    public Amadeus amadeus() {
        return Amadeus.builder(clientId, clientSecret).build();
    }
}

