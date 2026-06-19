package com.devansh.marketdata.rate;

import com.devansh.marketdata.config.MarketDataProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;
    private final MarketDataProperties properties;
    private final ObjectMapper objectMapper;
    private final Counter rejectionCounter;

    public RateLimitFilter(RateLimiter rateLimiter,
                           MarketDataProperties properties,
                           ObjectMapper objectMapper,
                           MeterRegistry meterRegistry) {
        this.rateLimiter = rateLimiter;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.rejectionCounter = Counter.builder("http_rate_limit_rejections_total").register(meterRegistry);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();

        if (path.equals("/api/auth/login")) {
            boolean allowed = rateLimiter.allow(
                    "login:" + clientIp(request),
                    properties.getRateLimit().getLoginMaxRequests(),
                    Duration.ofSeconds(properties.getRateLimit().getLoginWindowSeconds())
            );
            if (!allowed) {
                reject(response);
                return;
            }
        }

        if (path.startsWith("/api/market")) {
            boolean allowed = rateLimiter.allow(
                    "market:" + currentPrincipalOrIp(request),
                    properties.getRateLimit().getMarketMaxRequests(),
                    Duration.ofSeconds(properties.getRateLimit().getMarketWindowSeconds())
            );
            if (!allowed) {
                reject(response);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String currentPrincipalOrIp(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            return authentication.getName();
        }
        return clientIp(request);
    }

    private String clientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void reject(HttpServletResponse response) throws IOException {
        rejectionCounter.increment();
        response.setStatus(429);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Map.of(
                "timestamp", Instant.now().toString(),
                "status", 429,
                "error", "Too Many Requests",
                "message", "Rate limit exceeded"
        ));
    }
}
