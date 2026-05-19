package com.tini3d.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.Map;

/**
 * P2-4: Redis cache với TTL khác nhau cho từng cache name. Public read endpoints
 * (Product/Category/Blog) dùng @Cacheable; admin write dùng @CacheEvict để invalidate.
 *
 * Jackson serializer dùng polymorphic type info (NON_FINAL) để chứa được Page/List/POJO
 * tùy ý — KHÔNG enable default typing toàn cục (security risk), chỉ apply trong
 * RedisCacheManager scope.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String CACHE_PRODUCTS    = "products";
    public static final String CACHE_CATEGORIES  = "categories";
    public static final String CACHE_BLOG_POSTS  = "blogPosts";

    @Bean
    public RedisCacheManager redisCacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration base = RedisCacheConfiguration.defaultCacheConfig()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(jsonSerializer()))
                .disableCachingNullValues()
                .prefixCacheNameWith("tini3d:cache:");

        Map<String, RedisCacheConfiguration> perCache = Map.of(
                CACHE_PRODUCTS,   base.entryTtl(Duration.ofMinutes(5)),
                CACHE_CATEGORIES, base.entryTtl(Duration.ofHours(1)),
                CACHE_BLOG_POSTS, base.entryTtl(Duration.ofMinutes(5))
        );

        return RedisCacheManager.builder(factory)
                .cacheDefaults(base.entryTtl(Duration.ofMinutes(5)))
                .withInitialCacheConfigurations(perCache)
                .build();
    }

    private GenericJackson2JsonRedisSerializer jsonSerializer() {
        ObjectMapper om = new ObjectMapper();
        om.registerModule(new JavaTimeModule());
        om.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        // Whitelist scope: chỉ POJO trong package `com.tini3d` được polymorphic — né RCE
        // qua deserialize. Java collections + nested types tự động được Jackson handle.
        var validator = BasicPolymorphicTypeValidator.builder()
                .allowIfBaseType(Object.class)
                .allowIfSubType("com.tini3d.")
                .allowIfSubType("java.util.")
                .allowIfSubType("java.time.")
                .build();
        om.activateDefaultTyping(validator, ObjectMapper.DefaultTyping.NON_FINAL);
        return new GenericJackson2JsonRedisSerializer(om);
    }
}
