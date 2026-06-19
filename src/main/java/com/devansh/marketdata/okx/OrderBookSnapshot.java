package com.devansh.marketdata.okx;

import java.time.Instant;
import java.util.List;

public record OrderBookSnapshot(
        String symbol,
        Instant timestamp,
        Long seqId,
        List<OrderBookLevel> bids,
        List<OrderBookLevel> asks
) {
}
