package com.devansh.marketdata.session;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ActiveWebSocketRegistry {

    private static final Logger log = LoggerFactory.getLogger(ActiveWebSocketRegistry.class);

    private final Map<String, ActiveStream> activeStreamsByToken = new ConcurrentHashMap<>();

    public void register(String token, String username, WebSocketSession session, Runnable upstreamCloseCallback) {
        ActiveStream previous = activeStreamsByToken.put(token, new ActiveStream(username, session, upstreamCloseCallback));
        if (previous != null) {
            close(previous, CloseStatus.POLICY_VIOLATION.withReason("Another stream opened for the same session"));
        }
    }

    public void unregister(String token, String webSocketSessionId) {
        activeStreamsByToken.computeIfPresent(token, (key, stream) -> {
            if (stream.session().getId().equals(webSocketSessionId)) {
                return null;
            }
            return stream;
        });
    }

    public void closeToken(String token, String reason) {
        ActiveStream stream = activeStreamsByToken.remove(token);
        if (stream != null) {
            close(stream, CloseStatus.POLICY_VIOLATION.withReason(reason));
        }
    }

    private void close(ActiveStream stream, CloseStatus closeStatus) {
        try {
            stream.upstreamCloseCallback().run();
        } catch (Exception ex) {
            log.warn("Failed to close upstream OKX connection", ex);
        }

        WebSocketSession session = stream.session();
        if (session.isOpen()) {
            try {
                session.close(closeStatus);
            } catch (IOException ex) {
                log.warn("Failed to close client WebSocket session", ex);
            }
        }
    }

    private record ActiveStream(String username, WebSocketSession session, Runnable upstreamCloseCallback) {
    }
}
