package com.devansh.marketdata.rate;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@Profile("test")
public class InMemoryRateLimiter implements RateLimiter {

    private final Map<String, CounterWindow> windows = new ConcurrentHashMap<>();

    @Override
    public boolean allow(String key, int maxRequests, Duration window) {
        long windowId = System.currentTimeMillis() / window.toMillis();
        String mapKey = key + ':' + windowId;
        CounterWindow counter = windows.computeIfAbsent(mapKey, ignored -> new CounterWindow());
        return counter.count.incrementAndGet() <= maxRequests;
    }

    private static class CounterWindow {
        private final AtomicInteger count = new AtomicInteger();
    }
}
