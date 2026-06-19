package com.devansh.marketdata.market;

import com.devansh.marketdata.config.MarketDataProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

@Service
public class OkxMarketDataService {

    private static final Logger log = LoggerFactory.getLogger(OkxMarketDataService.class);

    private final RestClient okxRestClient;
    private final MarketDataProperties properties;
    private final Counter okxTickerRequestCounter;

    public OkxMarketDataService(RestClient okxRestClient,
                                MarketDataProperties properties,
                                MeterRegistry meterRegistry) {
        this.okxRestClient = okxRestClient;
        this.properties = properties;
        this.okxTickerRequestCounter = Counter.builder("okx_rest_ticker_requests_total").register(meterRegistry);
    }

    public List<MarketPairResponse> getTopSpotPairsByVolume() {
        okxTickerRequestCounter.increment();
        OkxTickerResponse response = okxRestClient.get()
                .uri("/api/v5/market/tickers?instType=SPOT")
                .retrieve()
                .body(OkxTickerResponse.class);

        if (response == null || response.getData() == null || !"0".equals(response.getCode())) {
            String message = response == null ? "empty response" : response.getMsg();
            log.warn("okx_tickers_failed message={}", message);
            throw new IllegalStateException("Failed to fetch OKX tickers");
        }

        return response.getData().stream()
                .sorted(Comparator.comparing(OkxTicker::sortableVolume).reversed())
                .limit(properties.getOkx().getTopPairsLimit())
                .map(this::toResponse)
                .toList();
    }

    private MarketPairResponse toResponse(OkxTicker ticker) {
        BigDecimal lastPrice = ticker.lastPrice();
        BigDecimal open24h = ticker.open24hPrice();
        BigDecimal changePercent = BigDecimal.ZERO;

        if (open24h.compareTo(BigDecimal.ZERO) > 0) {
            changePercent = lastPrice.subtract(open24h)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(open24h, 4, RoundingMode.HALF_UP);
        }

        return new MarketPairResponse(
                ticker.getInstId(),
                lastPrice,
                changePercent,
                ticker.volume24h()
        );
    }
}
