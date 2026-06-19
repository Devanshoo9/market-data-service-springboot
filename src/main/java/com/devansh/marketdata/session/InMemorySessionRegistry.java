package com.devansh.marketdata.session;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Profile("test")
public class InMemorySessionRegistry implements SessionRegistry {

    private final Map<String, SessionRecord> byUsername = new ConcurrentHashMap<>();
    private final ActiveWebSocketRegistry activeWebSocketRegistry;

    public InMemorySessionRegistry(ActiveWebSocketRegistry activeWebSocketRegistry) {
        this.activeWebSocketRegistry = activeWebSocketRegistry;
    }

    @Override
    public void startSession(String username, String token, Duration ttl) {
        SessionRecord old = byUsername.put(username, new SessionRecord(token, Instant.now().plus(ttl)));
        if (old != null && !Objects.equals(old.token(), token)) {
            activeWebSocketRegistry.closeToken(old.token(), "Session replaced");
        }
    }

    @Override
    public boolean isCurrentSession(String username, String token) {
        SessionRecord record = byUsername.get(username);
        return record != null && Objects.equals(record.token(), token) && record.expiresAt().isAfter(Instant.now());
    }

    @Override
    public void endSession(String username, String token) {
        byUsername.remove(username);
        activeWebSocketRegistry.closeToken(token, "Session ended");
    }

    private record SessionRecord(String token, Instant expiresAt) {
    }
}
