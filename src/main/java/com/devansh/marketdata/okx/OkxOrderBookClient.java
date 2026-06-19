package com.devansh.marketdata.okx;

import com.devansh.marketdata.config.MarketDataProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class OkxOrderBookClient implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(OkxOrderBookClient.class);

    private final String symbol;
    private final URI okxWebSocketUri;
    private final ObjectMapper objectMapper;
    private final MarketDataProperties properties;
    private final Consumer<OrderBookSnapshot> snapshotConsumer;
    private final Consumer<Throwable> errorConsumer;
    private final ScheduledExecutorService reconnectExecutor;
    private final OrderBookState orderBookState;
    private final Counter reconnectCounter;
    private final Counter messageCounter;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    private volatile WebSocket webSocket;
    private volatile int reconnectAttempts;

    public OkxOrderBookClient(String symbol,
                              URI okxWebSocketUri,
                              ObjectMapper objectMapper,
                              MarketDataProperties properties,
                              Consumer<OrderBookSnapshot> snapshotConsumer,
                              Consumer<Throwable> errorConsumer,
                              MeterRegistry meterRegistry) {
        this.symbol = symbol;
        this.okxWebSocketUri = okxWebSocketUri;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.snapshotConsumer = snapshotConsumer;
        this.errorConsumer = errorConsumer;
        this.reconnectExecutor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "okx-reconnect-" + symbol);
            thread.setDaemon(true);
            return thread;
        });
        this.orderBookState = new OrderBookState(symbol);
        this.reconnectCounter = Counter.builder("okx_ws_reconnects_total").tag("symbol", symbol).register(meterRegistry);
        this.messageCounter = Counter.builder("okx_ws_messages_total").tag("symbol", symbol).register(meterRegistry);
    }

    public void start() {
        connect();
    }

    private void connect() {
        if (closed.get()) {
            return;
        }

        HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .buildAsync(okxWebSocketUri, new OkxWebSocketListener())
                .thenAccept(ws -> {
                    this.webSocket = ws;
                    this.reconnectAttempts = 0;
                    sendSubscription(ws);
                    log.info("okx_ws_connected symbol={}", symbol);
                })
                .exceptionally(ex -> {
                    scheduleReconnect(ex);
                    return null;
                });
    }

    private void sendSubscription(WebSocket ws) {
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "op", "subscribe",
                    "args", new Object[]{Map.of("channel", "books", "instId", symbol)}
            ));
            ws.sendText(payload, true);
        } catch (Exception ex) {
            scheduleReconnect(ex);
        }
    }

    private void handleText(String message) {
        try {
            messageCounter.increment();
            JsonNode root = objectMapper.readTree(message);

            if (root.has("event")) {
                if ("error".equals(root.get("event").asText())) {
                    throw new IllegalStateException("OKX subscription error: " + message);
                }
                return;
            }

            JsonNode dataArray = root.get("data");
            if (dataArray == null || !dataArray.isArray()) {
                return;
            }

            String action = root.has("action") ? root.get("action").asText() : "update";
            for (JsonNode dataNode : dataArray) {
                OrderBookSnapshot snapshot = orderBookState.apply(
                        action,
                        dataNode,
                        properties.getOkx().getOrderBookDepth()
                );
                snapshotConsumer.accept(snapshot);
            }
        } catch (OrderBookValidationException validationException) {
            log.warn("okx_orderbook_validation_failed symbol={} message={}", symbol, validationException.getMessage());
            scheduleReconnect(validationException);
        } catch (Exception ex) {
            errorConsumer.accept(ex);
        }
    }

    private void scheduleReconnect(Throwable cause) {
        if (closed.get()) {
            return;
        }

        reconnectAttempts++;
        if (reconnectAttempts > properties.getOkx().getReconnect().getMaxAttempts()) {
            errorConsumer.accept(new IllegalStateException("OKX reconnect attempts exhausted", cause));
            close();
            return;
        }

        closeCurrentSocket();
        reconnectCounter.increment();
        long delayMs = reconnectDelayMs(reconnectAttempts);
        log.warn("okx_ws_reconnect_scheduled symbol={} attempt={} delayMs={} reason={}",
                symbol, reconnectAttempts, delayMs, cause.getMessage());
        reconnectExecutor.schedule(this::connect, delayMs, TimeUnit.MILLISECONDS);
    }

    private long reconnectDelayMs(int attempt) {
        long initial = properties.getOkx().getReconnect().getInitialDelayMs();
        long max = properties.getOkx().getReconnect().getMaxDelayMs();
        long calculated = initial * (1L << Math.min(attempt - 1, 10));
        return Math.min(calculated, max);
    }

    private void closeCurrentSocket() {
        WebSocket current = this.webSocket;
        if (current != null) {
            current.sendClose(WebSocket.NORMAL_CLOSURE, "reconnect");
        }
    }

    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            closeCurrentSocket();
            reconnectExecutor.shutdownNow();
            log.info("okx_ws_closed symbol={}", symbol);
        }
    }

    private class OkxWebSocketListener implements WebSocket.Listener {

        private final StringBuilder partialText = new StringBuilder();

        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            partialText.append(data);
            if (last) {
                String completeMessage = partialText.toString();
                partialText.setLength(0);
                handleText(completeMessage);
            }
            webSocket.request(1);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            if (!closed.get()) {
                scheduleReconnect(new IllegalStateException("OKX WebSocket closed: " + statusCode + " " + reason));
            }
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            scheduleReconnect(error);
        }
    }
}
