package com.devansh.marketdata.rate;

import java.time.Duration;

public interface RateLimiter {

    boolean allow(String key, int maxRequests, Duration window);
}
