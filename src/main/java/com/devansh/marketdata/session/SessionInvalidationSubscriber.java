package com.devansh.marketdata.session;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class SessionInvalidationSubscriber {

    private static final Logger log = LoggerFactory.getLogger(SessionInvalidationSubscriber.class);

    private final ActiveWebSocketRegistry activeWebSocketRegistry;

    public SessionInvalidationSubscriber(ActiveWebSocketRegistry activeWebSocketRegistry) {
        this.activeWebSocketRegistry = activeWebSocketRegistry;
    }

    public void handleMessage(String invalidatedToken) {
        log.info("session_invalidation_received");
        activeWebSocketRegistry.closeToken(invalidatedToken, "Session replaced or invalidated");
    }
}
