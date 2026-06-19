package com.devansh.marketdata.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient okxRestClient(MarketDataProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.getOkx().getRestBaseUrl())
                .build();
    }
}
