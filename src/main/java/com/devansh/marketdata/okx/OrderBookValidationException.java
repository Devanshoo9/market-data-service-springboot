package com.devansh.marketdata.okx;

public class OrderBookValidationException extends RuntimeException {

    public OrderBookValidationException(String message) {
        super(message);
    }
}
