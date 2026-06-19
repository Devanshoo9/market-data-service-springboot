package com.devansh.marketdata.websocket;

import com.devansh.marketdata.config.MarketDataProperties;
import com.devansh.marketdata.okx.OkxOrderBookClient;
import com.devansh.marketdata.okx.OkxOrderBookClientFactory;
import com.devansh.marketdata.rate.RateLimiter;
import com.devansh.marketdata.security.JwtService;
import com.devansh.marketdata.session.ActiveWebSocketRegistry;
import com.devansh.marketdata.session.SessionRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Component
public class OrderBookWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(OrderBookWebSocketHandler.class);
    private static final Pattern OKX_SPOT_SYMBOL_PATTERN = Pattern.compile("^[A-Z0-9]+-[A-Z0-9]+$");

    private final JwtService jwtService;
    private final SessionRegistry sessionRegistry;
    private final ActiveWebSocketRegistry activeWebSocketRegistry;
    private final OkxOrderBookClientFactory okxOrderBookClientFactory;
    private final ObjectMapper objectMapper;
    private final RateLimiter rateLimiter;
    private final MarketDataProperties properties;
    private final Map<String, OkxOrderBookClient> okxClientsByWebSocketSessionId = new ConcurrentHashMap<>();
    private final Counter clientConnectionCounter;
    private final Counter clientDisconnectCounter;

    public OrderBookWebSocketHandler(JwtService jwtService,
                                     SessionRegistry sessionRegistry,
                                     ActiveWebSocketRegistry activeWebSocketRegistry,
                                     OkxOrderBookClientFactory okxOrderBookClientFactory,
                                     ObjectMapper objectMapper,
                                     RateLimiter rateLimiter,
                                     MarketDataProperties properties,
                                     MeterRegistry meterRegistry) {
        this.jwtService = jwtService;
        this.sessionRegistry = sessionRegistry;
        this.activeWebSocketRegistry = activeWebSocketRegistry;
        this.okxOrderBookClientFactory = okxOrderBookClientFactory;
        this.objectMapper = objectMapper;
        this.rateLimiter = rateLimiter;
        this.properties = properties;
        this.clientConnectionCounter = Counter.builder("client_ws_connections_total").register(meterRegistry);
        this.clientDisconnectCounter = Counter.builder("client_ws_disconnects_total").register(meterRegistry);
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        ConnectionRequest request = parseRequest(session.getUri());

        if (request.token() == null || request.symbol() == null) {
            session.close(CloseStatus.BAD_DATA.withReason("token and symbol are required"));
            return;
        }

        if (!OKX_SPOT_SYMBOL_PATTERN.matcher(request.symbol()).matches()) {
            session.close(CloseStatus.BAD_DATA.withReason("invalid symbol format"));
            return;
        }

        String username;
        try {
            username = jwtService.extractUsername(request.token());
        } catch (Exception ex) {
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("invalid token"));
            return;
        }

        if (!sessionRegistry.isCurrentSession(username, request.token())) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("session is no longer active"));
            return;
        }

        boolean allowed = rateLimiter.allow(
                "ws:" + username,
                properties.getRateLimit().getWebsocketMaxRequests(),
                Duration.ofSeconds(properties.getRateLimit().getWebsocketWindowSeconds())
        );
        if (!allowed) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("websocket rate limit exceeded"));
            return;
        }

        OkxOrderBookClient okxClient = okxOrderBookClientFactory.create(
                request.symbol(),
                snapshot -> send(session, snapshot),
                error -> sendErrorAndClose(session, error)
        );

        okxClientsByWebSocketSessionId.put(session.getId(), okxClient);
        activeWebSocketRegistry.register(request.token(), username, session, okxClient::close);
        okxClient.start();
        clientConnectionCounter.increment();
        log.info("client_ws_connected username={} symbol={}", username, request.symbol());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        OkxOrderBookClient okxClient = okxClientsByWebSocketSessionId.remove(session.getId());
        if (okxClient != null) {
            okxClient.close();
        }
        String token = queryParams(session.getUri()).get("token");
        if (token != null) {
            activeWebSocketRegistry.unregister(token, session.getId());
        }
        clientDisconnectCounter.increment();
        log.info("client_ws_closed sessionId={} status={}", session.getId(), status);
    }

    private void send(WebSocketSession session, Object payload) {
        if (!session.isOpen()) {
            return;
        }
        synchronized (session) {
            try {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
            } catch (IOException ex) {
                log.warn("client_ws_send_failed sessionId={}", session.getId(), ex);
            }
        }
    }

    private void sendErrorAndClose(WebSocketSession session, Throwable error) {
        log.warn("orderbook_stream_failed sessionId={} message={}", session.getId(), error.getMessage());
        send(session, Map.of("type", "ERROR", "message", "Order book stream unavailable"));
        try {
            if (session.isOpen()) {
                session.close(CloseStatus.SERVER_ERROR.withReason("upstream unavailable"));
            }
        } catch (IOException ex) {
            log.warn("client_ws_close_failed sessionId={}", session.getId(), ex);
        }
    }

    private ConnectionRequest parseRequest(URI uri) {
        Map<String, String> params = queryParams(uri);
        String symbol = params.get("symbol");
        if (symbol != null) {
            symbol = symbol.trim().toUpperCase();
        }
        return new ConnectionRequest(params.get("token"), symbol);
    }

    private Map<String, String> queryParams(URI uri) {
        if (uri == null) {
            return Map.of();
        }
        Map<String, List<String>> params = UriComponentsBuilder.fromUri(uri).build().getQueryParams();
        return params.entrySet().stream()
                .filter(entry -> !entry.getValue().isEmpty())
                .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().get(0)));
    }

    private record ConnectionRequest(String token, String symbol) {
    }
}
