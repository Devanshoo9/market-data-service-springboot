package com.devansh.marketdata.okx;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.CRC32;

public class OrderBookChecksumValidator {

    public void validate(OrderBookSnapshot snapshot, Integer expectedChecksum) {
        if (expectedChecksum == null || expectedChecksum == 0) {
            return;
        }

        int actualChecksum = checksum(snapshot.bids(), snapshot.asks());
        if (actualChecksum != expectedChecksum) {
            throw new OrderBookValidationException(
                    "Order book checksum mismatch. expected=" + expectedChecksum + ", actual=" + actualChecksum
            );
        }
    }

    int checksum(List<OrderBookLevel> bids, List<OrderBookLevel> asks) {
        StringBuilder builder = new StringBuilder();
        int maxLevels = Math.min(25, Math.max(bids.size(), asks.size()));

        for (int i = 0; i < maxLevels; i++) {
            if (i < bids.size()) {
                append(builder, bids.get(i).price());
                append(builder, bids.get(i).size());
            }
            if (i < asks.size()) {
                append(builder, asks.get(i).price());
                append(builder, asks.get(i).size());
            }
        }

        CRC32 crc32 = new CRC32();
        crc32.update(builder.toString().getBytes(StandardCharsets.UTF_8));
        return (int) crc32.getValue();
    }

    private void append(StringBuilder builder, String value) {
        if (!builder.length() == 0) {
            builder.append(':');
        }
        builder.append(value);
    }
}
