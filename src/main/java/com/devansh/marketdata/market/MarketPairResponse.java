package com.devansh.marketdata.market;

import java.math.BigDecimal;

public record MarketPairResponse(
        String symbol,
        BigDecimal lastPrice,
        BigDecimal change24hPercent,
        BigDecimal volume24h
) {
}
