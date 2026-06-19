package com.devansh.marketdata.okx;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderBookStateTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void applyShouldMergeSnapshotAndUpdate() throws Exception {
        OrderBookState state = new OrderBookState("BTC-USDT");
        JsonNode snapshot = objectMapper.readTree("""
                {
                  "seqId": 10,
                  "bids": [["100", "1"], ["99", "2"]],
                  "asks": [["101", "1.5"]],
                  "checksum": 0
                }
                """);
        state.apply("snapshot", snapshot, 15);

        JsonNode update = objectMapper.readTree("""
                {
                  "prevSeqId": 10,
                  "seqId": 11,
                  "bids": [["100", "0"], ["98", "3"]],
                  "asks": [["101", "2"]],
                  "checksum": 0
                }
                """);
        OrderBookSnapshot result = state.apply("update", update, 15);

        assertEquals("98", result.bids().get(1).price());
        assertEquals("2", result.asks().get(0).size());
    }

    @Test
    void applyShouldRejectSequenceGap() throws Exception {
        OrderBookState state = new OrderBookState("BTC-USDT");
        JsonNode snapshot = objectMapper.readTree("""
                {"seqId": 10, "bids": [["100", "1"]], "asks": [["101", "1"]], "checksum": 0}
                """);
        state.apply("snapshot", snapshot, 15);

        JsonNode update = objectMapper.readTree("""
                {"prevSeqId": 8, "seqId": 11, "bids": [], "asks": [], "checksum": 0}
                """);
        assertThrows(OrderBookValidationException.class, () -> state.apply("update", update, 15));
    }
}
