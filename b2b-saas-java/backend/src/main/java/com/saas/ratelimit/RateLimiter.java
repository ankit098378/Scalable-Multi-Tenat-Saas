package com.saas.ratelimit;

import com.saas.config.AppProperties;
import com.saas.domain.enums.PlanTier;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed-window rate limiter backed by Redis, with an in-memory fallback so the API
 * still functions (degraded) if Redis is temporarily unavailable.
 */
@Component
@RequiredArgsConstructor
public class RateLimiter {

    private final StringRedisTemplate redis;
    private final AppProperties properties;
    private final Map<String, Window> fallback = new ConcurrentHashMap<>();

    public boolean allow(String tenantId, PlanTier tier) {
        int limit = limitFor(tier);
        int windowSeconds = properties.getRateLimit().getWindowSeconds();
        String key = "ratelimit:" + tenantId;

        try {
            Long count = redis.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redis.expire(key, Duration.ofSeconds(windowSeconds));
            }
            return count == null || count <= limit;
        } catch (Exception redisDown) {
            return fallbackAllow(key, limit, windowSeconds);
        }
    }

    private int limitFor(PlanTier tier) {
        return switch (tier) {
            case FREE -> properties.getRateLimit().getFree();
            case PRO -> properties.getRateLimit().getPro();
            case ENTERPRISE -> properties.getRateLimit().getEnterprise();
        };
    }

    private boolean fallbackAllow(String key, int limit, int windowSeconds) {
        long now = System.currentTimeMillis();
        Window window = fallback.compute(key, (k, existing) -> {
            if (existing == null || now - existing.start() > windowSeconds * 1000L) {
                return new Window(now, new AtomicInteger(0));
            }
            return existing;
        });
        return window.count().incrementAndGet() <= limit;
    }

    private record Window(long start, AtomicInteger count) {
    }
}
