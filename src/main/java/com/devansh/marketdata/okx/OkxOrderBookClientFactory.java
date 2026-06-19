package com.devansh.marketdata.okx;

import com.devansh.marketdata.config.MarketDataProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.function.Consumer;

@Component
public class OkxOrderBookClientFactory {

    private final MarketDataProperties properties;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;

    public OkxOrderBookClientFactory(MarketDataProperties properties,
                                     ObjectMapper objectMapper,
                                     MeterRegistry meterRegistry) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.meterRegistry = meterRegistry;
    }

    public OkxOrderBookClient create(String symbol,
                                     Consumer<OrderBookSnapshot> snapshotConsumer,
                                     Consumer<Throwable> errorConsumer) {
        return new OkxOrderBookClient(
                symbol,
                URI.create(properties.getOkx().getWsPublicUrl()),
                objectMapper,
                properties,
                snapshotConsumer,
                errorConsumer,
                meterRegistry
        );
    }
}
