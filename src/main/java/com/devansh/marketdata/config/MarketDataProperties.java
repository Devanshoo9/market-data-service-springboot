package com.devansh.marketdata.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "marketdata")
public class MarketDataProperties {

    private Jwt jwt = new Jwt();
    private Okx okx = new Okx();
    private Session session = new Session();
    private RateLimit rateLimit = new RateLimit();

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public Okx getOkx() {
        return okx;
    }

    public void setOkx(Okx okx) {
        this.okx = okx;
    }

    public Session getSession() {
        return session;
    }

    public void setSession(Session session) {
        this.session = session;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(RateLimit rateLimit) {
        this.rateLimit = rateLimit;
    }

    public static class Jwt {
        private String issuer;
        private String secret;
        private long expirationMinutes;

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getExpirationMinutes() {
            return expirationMinutes;
        }

        public void setExpirationMinutes(long expirationMinutes) {
            this.expirationMinutes = expirationMinutes;
        }
    }

    public static class Okx {
        private String restBaseUrl;
        private String wsPublicUrl;
        private int topPairsLimit;
        private int orderBookDepth;
        private Reconnect reconnect = new Reconnect();

        public String getRestBaseUrl() {
            return restBaseUrl;
        }

        public void setRestBaseUrl(String restBaseUrl) {
            this.restBaseUrl = restBaseUrl;
        }

        public String getWsPublicUrl() {
            return wsPublicUrl;
        }

        public void setWsPublicUrl(String wsPublicUrl) {
            this.wsPublicUrl = wsPublicUrl;
        }

        public int getTopPairsLimit() {
            return topPairsLimit;
        }

        public void setTopPairsLimit(int topPairsLimit) {
            this.topPairsLimit = topPairsLimit;
        }

        public int getOrderBookDepth() {
            return orderBookDepth;
        }

        public void setOrderBookDepth(int orderBookDepth) {
            this.orderBookDepth = orderBookDepth;
        }

        public Reconnect getReconnect() {
            return reconnect;
        }

        public void setReconnect(Reconnect reconnect) {
            this.reconnect = reconnect;
        }
    }

    public static class Reconnect {
        private long initialDelayMs;
        private long maxDelayMs;
        private int maxAttempts;

        public long getInitialDelayMs() {
            return initialDelayMs;
        }

        public void setInitialDelayMs(long initialDelayMs) {
            this.initialDelayMs = initialDelayMs;
        }

        public long getMaxDelayMs() {
            return maxDelayMs;
        }

        public void setMaxDelayMs(long maxDelayMs) {
            this.maxDelayMs = maxDelayMs;
        }

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }
    }

    public static class Session {
        private long ttlMinutes;
        private String redisUserTokenPrefix;
        private String redisTokenUserPrefix;
        private String invalidationChannel;

        public long getTtlMinutes() {
            return ttlMinutes;
        }

        public void setTtlMinutes(long ttlMinutes) {
            this.ttlMinutes = ttlMinutes;
        }

        public String getRedisUserTokenPrefix() {
            return redisUserTokenPrefix;
        }

        public void setRedisUserTokenPrefix(String redisUserTokenPrefix) {
            this.redisUserTokenPrefix = redisUserTokenPrefix;
        }

        public String getRedisTokenUserPrefix() {
            return redisTokenUserPrefix;
        }

        public void setRedisTokenUserPrefix(String redisTokenUserPrefix) {
            this.redisTokenUserPrefix = redisTokenUserPrefix;
        }

        public String getInvalidationChannel() {
            return invalidationChannel;
        }

        public void setInvalidationChannel(String invalidationChannel) {
            this.invalidationChannel = invalidationChannel;
        }
    }

    public static class RateLimit {
        private int loginMaxRequests;
        private long loginWindowSeconds;
        private int marketMaxRequests;
        private long marketWindowSeconds;
        private int websocketMaxRequests;
        private long websocketWindowSeconds;

        public int getLoginMaxRequests() {
            return loginMaxRequests;
        }

        public void setLoginMaxRequests(int loginMaxRequests) {
            this.loginMaxRequests = loginMaxRequests;
        }

        public long getLoginWindowSeconds() {
            return loginWindowSeconds;
        }

        public void setLoginWindowSeconds(long loginWindowSeconds) {
            this.loginWindowSeconds = loginWindowSeconds;
        }

        public int getMarketMaxRequests() {
            return marketMaxRequests;
        }

        public void setMarketMaxRequests(int marketMaxRequests) {
            this.marketMaxRequests = marketMaxRequests;
        }

        public long getMarketWindowSeconds() {
            return marketWindowSeconds;
        }

        public void setMarketWindowSeconds(long marketWindowSeconds) {
            this.marketWindowSeconds = marketWindowSeconds;
        }

        public int getWebsocketMaxRequests() {
            return websocketMaxRequests;
        }

        public void setWebsocketMaxRequests(int websocketMaxRequests) {
            this.websocketMaxRequests = websocketMaxRequests;
        }

        public long getWebsocketWindowSeconds() {
            return websocketWindowSeconds;
        }

        public void setWebsocketWindowSeconds(long websocketWindowSeconds) {
            this.websocketWindowSeconds = websocketWindowSeconds;
        }
    }
}
