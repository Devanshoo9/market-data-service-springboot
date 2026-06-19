package com.devansh.marketdata.okx;

public class OrderBookSequenceValidator {

    public void validate(Long lastSeqId, Long prevSeqId, Long seqId) {
        if (lastSeqId == null || prevSeqId == null || seqId == null) {
            return;
        }
        if (!lastSeqId.equals(prevSeqId)) {
            throw new OrderBookValidationException(
                    "Order book sequence gap detected. expected prevSeqId=" + lastSeqId + ", actual prevSeqId=" + prevSeqId
            );
        }
        if (seqId < prevSeqId) {
            throw new OrderBookValidationException("Order book sequence moved backwards");
        }
    }
}
