package com.hofaabasics.storefront.catalog.adapter.out.cache;

import com.hofaabasics.storefront.catalog.domain.port.in.ProductDetails;
import java.time.Duration;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

/** Phase 5: cache aside for product reads. Redis keys look like hofaa:v1:product::<tenant>:<sku>. */
@Configuration
@EnableCaching
class CatalogCacheConfig {

    @Bean
    RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        // Spring Data Redis 4 with Lettuce writes and evicts asynchronously by default;
        // immediateWrites() makes @CacheEvict finish before the method returns, which cache aside needs.
        var writer = RedisCacheWriter.create(connectionFactory, c -> c.immediateWrites());
        var base = RedisCacheConfiguration.defaultCacheConfig()
                .disableCachingNullValues()
                .prefixCacheNameWith("hofaa:v1:");          // bump to v2 when ProductDetails changes shape
        return RedisCacheManager.builder(writer)
                .withCacheConfiguration("product", base.entryTtl(Duration.ofMinutes(10))
                        .serializeValuesWith(SerializationPair.fromSerializer(
                                new JacksonJsonRedisSerializer<>(ProductDetails.class))))   // typed: no class names stored in Redis
                .disableCreateOnMissingCache()              // a misspelled cache name fails instead of silently using defaults
                .build();
    }
}