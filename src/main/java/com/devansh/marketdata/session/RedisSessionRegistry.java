package com.devansh.marketdata.session;

import com.devansh.marketdata.config.MarketDataProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Objects;

@Service
@Profile("!test")
public class RedisSessionRegistry implements SessionRegistry {

    private static final Logger log = LoggerFactory.getLogger(RedisSessionRegistry.class);

    private final StringRedisTemplate redisTemplate;
    private final MarketDataProperties properties;

    public RedisSessionRegistry(StringRedisTemplate redisTemplate, MarketDataProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    @Override
    public void startSession(String username, String token, Duration ttl) {
        String userTokenKey = userTokenKey(username);
        String oldToken = redisTemplate.opsForValue().get(userTokenKey);

        redisTemplate.opsForValue().set(userTokenKey, token, ttl);
        redisTemplate.opsForValue().set(tokenUserKey(token), username, ttl);

        if (oldToken != null && !oldToken.equals(token)) {
            redisTemplate.delete(tokenUserKey(oldToken));
            redisTemplate.convertAndSend(properties.getSession().getInvalidationChannel(), oldToken);
            log.info("session_replaced username={}", username);
        }
    }

    @Override
    public boolean isCurrentSession(String username, String token) {
        String currentToken = redisTemplate.opsForValue().get(userTokenKey(username));
        String mappedUsername = redisTemplate.opsForValue().get(tokenUserKey(token));
        return Objects.equals(token, currentToken) && Objects.equals(username, mappedUsername);
    }

    @Override
    public void endSession(String username, String token) {
        String currentToken = redisTemplate.opsForValue().get(userTokenKey(username));
        if (Objects.equals(currentToken, token)) {
            redisTemplate.delete(userTokenKey(username));
        }
        redisTemplate.delete(tokenUserKey(token));
        redisTemplate.convertAndSend(properties.getSession().getInvalidationChannel(), token);
    }

    private String userTokenKey(String username) {
        return properties.getSession().getRedisUserTokenPrefix() + username;
    }

    private String tokenUserKey(String token) {
        return properties.getSession().getRedisTokenUserPrefix() + token;
    }
}
