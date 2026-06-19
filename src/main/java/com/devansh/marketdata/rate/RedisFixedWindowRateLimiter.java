package com.devansh.marketdata.rate;

import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@Profile("!test")
public class RedisFixedWindowRateLimiter implements RateLimiter {

    private final StringRedisTemplate redisTemplate;

    public RedisFixedWindowRateLimiter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean allow(String key, int maxRequests, Duration window) {
        long windowId = System.currentTimeMillis() / window.toMillis();
        String redisKey = "marketdata:rate:" + key + ":" + windowId;
        Long count = redisTemplate.opsForValue().increment(redisKey);
        if (count != null && count == 1) {
            redisTemplate.expire(redisKey, window.plusSeconds(5));
        }
        return count != null && count <= maxRequests;
    }
}
