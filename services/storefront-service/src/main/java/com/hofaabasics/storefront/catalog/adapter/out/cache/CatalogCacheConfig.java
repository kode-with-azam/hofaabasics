package com.hofaabasics.storefront.catalog.adapter.out.cache;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.hofaabasics.storefront.catalog.domain.port.in.ProductDetails;

/** Phase 5: cache aside for product reads. Redis keys look like hofaa:v1:product::<tenant>:<sku>. */
@Configuration
@EnableCaching
class CatalogCacheConfig implements CachingConfigurer {
    
    private static final Logger log = LoggerFactory.getLogger(CatalogCacheConfig.class);

    @Bean
    RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        // Spring Data Redis 4 with Lettuce writes and evicts asynchronously by default;
        // immediateWrites() makes @CacheEvict finish before the method returns, which cache aside needs.
        var writer = RedisCacheWriter.create(connectionFactory, c -> c.immediateWrites());
        var base = RedisCacheConfiguration.defaultCacheConfig()
                .disableCachingNullValues()
                .prefixCacheNameWith("hofaa:v1:");          // bump to v2 when ProductDetails changes shape
        return RedisCacheManager.builder(writer)
                .withCacheConfiguration("product", base
                .entryTtl((key, value) -> Duration.ofSeconds(600 + ThreadLocalRandom.current().nextInt(-60, 61)))  // 9 to 11 min
                .serializeValuesWith(SerializationPair.fromSerializer(
                        new JacksonJsonRedisSerializer<>(ProductDetails.class))))   // typed: no class names stored in Redis
                .disableCreateOnMissingCache()              // a misspelled cache name fails instead of silently using defaults
                .build();
    }

    /** Redis is an optimization, not a dependency: on a Redis error, read from MongoDB and log it. */
    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
                log.warn("Cache get failed for {} {}, reading from the database: {}", cache.getName(), key, e.getMessage());
            }
            @Override public void handleCachePutError(RuntimeException e, Cache cache, Object key, Object value) {
                log.warn("Cache put failed for {} {}: {}", cache.getName(), key, e.getMessage());
            }
            @Override public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
                // the old value may be served until its TTL ends (at most 11 minutes)
                log.error("Cache evict failed for {} {}: stale value possible until TTL: {}", cache.getName(), key, e.getMessage());
            }
            @Override public void handleCacheClearError(RuntimeException e, Cache cache) {
                log.error("Cache clear failed for {}: {}", cache.getName(), e.getMessage());
            }
        };
    }
}