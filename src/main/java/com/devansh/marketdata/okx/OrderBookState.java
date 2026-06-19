package com.devansh.marketdata.okx;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class OrderBookState {

    private final String symbol;
    private final TreeMap<BigDecimal, Level> bids = new TreeMap<>(Comparator.reverseOrder());
    private final TreeMap<BigDecimal, Level> asks = new TreeMap<>();
    private final OrderBookSequenceValidator sequenceValidator = new OrderBookSequenceValidator();
    private final OrderBookChecksumValidator checksumValidator = new OrderBookChecksumValidator();
    private Long lastSeqId;

    public OrderBookState(String symbol) {
        this.symbol = symbol;
    }

    public OrderBookSnapshot apply(String action, JsonNode dataNode, int depth) {
        Long seqId = longValue(dataNode.get("seqId"));
        Long prevSeqId = longValue(dataNode.get("prevSeqId"));
        Integer checksum = intValue(dataNode.get("checksum"));

        if ("snapshot".equals(action)) {
            bids.clear();
            asks.clear();
            applySide(bids, dataNode.get("bids"));
            applySide(asks, dataNode.get("asks"));
            lastSeqId = seqId;
        } else {
            sequenceValidator.validate(lastSeqId, prevSeqId, seqId);
            applySide(bids, dataNode.get("bids"));
            applySide(asks, dataNode.get("asks"));
            if (seqId != null) {
                lastSeqId = seqId;
            }
        }

        OrderBookSnapshot snapshot = snapshot(Math.max(depth, 25));
        checksumValidator.validate(snapshot, checksum);
        return snapshot(depth);
    }

    public OrderBookSnapshot snapshot(int depth) {
        return new OrderBookSnapshot(
                symbol,
                Instant.now(),
                lastSeqId,
                topLevels(bids, depth),
                topLevels(asks, depth)
        );
    }

    private void applySide(TreeMap<BigDecimal, Level> bookSide, JsonNode levelsNode) {
        if (levelsNode == null || !levelsNode.isArray()) {
            return;
        }

        for (JsonNode levelNode : levelsNode) {
            if (!levelNode.isArray() || levelNode.size() < 2) {
                continue;
            }
            String priceText = levelNode.get(0).asText();
            String sizeText = levelNode.get(1).asText();
            BigDecimal price = new BigDecimal(priceText);
            BigDecimal size = new BigDecimal(sizeText);

            if (size.compareTo(BigDecimal.ZERO) == 0) {
                bookSide.remove(price);
            } else {
                bookSide.put(price, new Level(priceText, sizeText));
            }
        }
    }

    private List<OrderBookLevel> topLevels(TreeMap<BigDecimal, Level> side, int depth) {
        List<OrderBookLevel> levels = new ArrayList<>();
        int count = 0;
        for (Map.Entry<BigDecimal, Level> entry : side.entrySet()) {
            if (count >= depth) {
                break;
            }
            Level level = entry.getValue();
            levels.add(new OrderBookLevel(level.price(), level.size()));
            count++;
        }
        return levels;
    }

    private Long longValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return node.asLong();
    }

    private Integer intValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return node.asInt();
    }

    private record Level(String price, String size) {
    }
}
