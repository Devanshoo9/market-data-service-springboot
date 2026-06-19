package com.devansh.marketdata.okx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderBookSequenceValidatorTest {

    private final OrderBookSequenceValidator validator = new OrderBookSequenceValidator();

    @Test
    void validateShouldPassWhenPreviousSequenceMatchesLastSequence() {
        assertDoesNotThrow(() -> validator.validate(100L, 100L, 101L));
    }

    @Test
    void validateShouldFailWhenSequenceGapIsDetected() {
        assertThrows(OrderBookValidationException.class, () -> validator.validate(100L, 98L, 101L));
    }
}
