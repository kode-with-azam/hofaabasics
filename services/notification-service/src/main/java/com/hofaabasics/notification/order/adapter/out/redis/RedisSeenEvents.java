package com.hofaabasics.notification.order.adapter.out.redis;

import com.hofaabasics.notification.order.domain.port.out.SeenEvents;
import java.time.Duration;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
class RedisSeenEvents implements SeenEvents {

    private static final Duration KEEP = Duration.ofDays(14);   // longer than Kafka's 7 days (docs/retention.md)

    private final StringRedisTemplate redis;

    RedisSeenEvents(StringRedisTemplate redis) { this.redis = redis; }

    @Override
    public boolean firstTime(UUID eventId) {
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key(eventId), "1", KEEP));   // SET … NX EX
    }

    @Override
    public void forget(UUID eventId) { redis.delete(key(eventId)); }

    private static String key(UUID eventId) { return "notif:" + eventId; }
}