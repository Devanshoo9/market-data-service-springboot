# Market Data Service

Production-style backend service that acts as a proxy between client applications and OKX public market data APIs.

The service exposes authenticated REST APIs for market overview data and an authenticated WebSocket endpoint for live order book streaming. Clients never connect to OKX directly.

## Scope

Implemented backend-only scope:

- Spring Boot 3 / Java 17 / Maven project
- Custom Spring Security with JWT
- Database-backed users using PostgreSQL and Flyway
- Redis-backed single-session registry for multi-instance deployments
- Redis-backed rate limiting
- OKX public REST integration for top spot pairs
- OKX public WebSocket integration for live order book data
- OKX reconnect with exponential backoff
- Order book sequence validation using `seqId` / `prevSeqId`
- Order book checksum validation when OKX provides a non-zero checksum
- Structured JSON logs
- Micrometer metrics and Prometheus endpoint
- Unit and integration tests
- Dockerfile and Docker Compose

No frontend is included.

## Runtime Architecture

```text
Client
  |
  | REST /api/auth/login
  | REST /api/market/top-pairs
  | WS   /ws/orderbook?token=<JWT>&symbol=BTC-USDT
  v
Spring Boot Market Data Service
  |
  | REST: https://www.okx.com/api/v5/market/tickers?instType=SPOT
  | WS:   wss://ws.okx.com:8443/ws/v5/public
  v
OKX Public Market Data API
```

## API Contract

### Login

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password123"
}
```

Response:

```json
{
  "tokenType": "Bearer",
  "accessToken": "<jwt>",
  "expiresAt": "2026-06-19T10:30:00Z",
  "username": "admin"
}
```

### Top 20 Spot Pairs

```http
GET /api/market/top-pairs
Authorization: Bearer <jwt>
```

Response fields:

```json
[
  {
    "symbol": "BTC-USDT",
    "lastPrice": 65000.12,
    "change24hPercent": 1.2345,
    "volume24h": 123456789.12
  }
]
```

### Live Order Book Stream

```text
ws://localhost:8080/ws/orderbook?token=<jwt>&symbol=BTC-USDT
```

The backend subscribes to OKX `books` channel for the selected symbol and streams top 15 bids and asks to the client.

Response message:

```json
{
  "symbol": "BTC-USDT",
  "timestamp": "2026-06-19T10:00:00Z",
  "seqId": 123456789,
  "bids": [
    { "price": "65000.1", "size": "0.5" }
  ],
  "asks": [
    { "price": "65001.0", "size": "0.8" }
  ]
}
```

## Local Execution

### Option 1: Docker Compose

```bash
docker compose up --build
```

Application:

```text
http://localhost:8080
```

Health:

```text
http://localhost:8080/actuator/health
```

Prometheus metrics:

```text
http://localhost:8080/actuator/prometheus
```

### Option 2: Maven with Local PostgreSQL and Redis

Required services:

- PostgreSQL 16+
- Redis 7+
- Java 17
- Maven 3.9+

Start the application:

```bash
mvn spring-boot:run
```

Environment variables:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/marketdata
export DB_USERNAME=marketdata
export DB_PASSWORD=marketdata
export REDIS_HOST=localhost
export REDIS_PORT=6379
export JWT_SECRET=change-this-secret-to-at-least-32-characters-for-prod
```

## Eclipse Import

Import as an existing Maven project:

```text
File -> Import -> Maven -> Existing Maven Projects
```

Select the project root folder and run:

```text
com.devansh.marketdata.MarketDataServiceApplication
```

## Default User

Flyway inserts one default database-backed user:

```text
username: admin
password: password123
```

Password is stored as BCrypt hash in PostgreSQL.

## Single-Session Enforcement

Single-session enforcement is implemented through Redis-backed session ownership.

When a user logs in, the service stores the latest JWT token under the username key in Redis. If the same user logs in again, the previous token is removed and an invalidation event is published through Redis Pub/Sub. Every running application instance listens to this invalidation channel and closes any local WebSocket stream using the old token. REST requests are also rejected when the JWT is valid cryptographically but is no longer the current token in Redis.

This design works for single-instance and multi-instance deployments behind a load balancer.

Implementation classes:

```text
RedisSessionRegistry
SessionInvalidationSubscriber
ActiveWebSocketRegistry
JwtAuthenticationFilter
OrderBookWebSocketHandler
```

## Rate Limiting

Rate limiting is Redis-backed and uses fixed windows.

Configured limits:

```text
/api/auth/login      -> default 5 requests / 60 seconds / IP
/api/market/**       -> default 120 requests / 60 seconds / user
/ws/orderbook        -> default 30 connection attempts / 60 seconds / user
```

Implementation classes:

```text
RedisFixedWindowRateLimiter
RateLimitFilter
OrderBookWebSocketHandler
```

## OKX Reconnect and Order Book Integrity

The OKX WebSocket client reconnects with exponential backoff when:

- connection fails
- OKX closes the connection
- order book sequence gap is detected
- checksum validation fails

Order book integrity checks:

- Snapshot initializes local order book state.
- Incremental updates are merged into local order book state.
- `prevSeqId` must match the last processed `seqId`.
- `seqId` must not move backwards.
- OKX checksum is validated when it is present and non-zero.
- If checksum is `0`, sequence validation remains the primary integrity check.

Implementation classes:

```text
OkxOrderBookClient
OrderBookState
OrderBookSequenceValidator
OrderBookChecksumValidator
```

## Metrics

Available through Actuator and Prometheus:

```text
auth_login_success_total
auth_login_failure_total
http_rate_limit_rejections_total
okx_rest_ticker_requests_total
okx_ws_messages_total
okx_ws_reconnects_total
client_ws_connections_total
client_ws_disconnects_total
```

## Tests

Run:

```bash
mvn test
```

Included tests:

```text
OrderBookSequenceValidatorTest
OrderBookStateTest
AuthIntegrationTest
```

Test profile uses H2 and in-memory session/rate limiter implementations to keep tests deterministic.

## Assumptions

- Only OKX public endpoints are used; no OKX API key is required.
- Client authentication is handled by this service using JWT.
- Users are stored in PostgreSQL.
- Redis is available for rate limiting and distributed session ownership.
- One active login session per username is allowed.
- One active order book WebSocket stream per active token is allowed.
- Market overview is request/response REST.
- Order book data is live-streamed through backend WebSocket.
- Frontend/UI is intentionally excluded.

## Known Limitations

- Rate limiting uses fixed windows; token bucket or sliding window can be added for smoother traffic shaping.
- Default user is seeded for assignment execution; production onboarding should use an admin-managed user flow.
- WebSocket token is passed as a query parameter for simple testing; production browser clients should prefer a secure cookie or short-lived WebSocket ticket.
- The service opens one upstream OKX WebSocket per client stream; a production optimization would share upstream symbol subscriptions and fan out to multiple clients.
- Checksum validation is skipped when OKX sends checksum value `0`.
- No frontend is included.

## Git Commands

```bash
git init
git add .
git commit -m "Initial production-style market data service"
git branch -M main
git remote add origin <YOUR_REPO_URL>
git push -u origin main
```
