package com.relax.owl.common.cache.provider.redis;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class RedisConfigTest {

    @Test
    void buildsRedisTemplateStringTemplateAndCacheManager() {
        var config = new RedisConfig();
        var factory = mock(RedisConnectionFactory.class);

        var redisTemplate = config.redisTemplate(factory);
        assertSame(factory, redisTemplate.getConnectionFactory());
        assertInstanceOf(StringRedisSerializer.class, redisTemplate.getKeySerializer());
        assertInstanceOf(StringRedisSerializer.class, redisTemplate.getHashKeySerializer());
        assertInstanceOf(GenericJacksonJsonRedisSerializer.class, redisTemplate.getValueSerializer());
        assertInstanceOf(GenericJacksonJsonRedisSerializer.class, redisTemplate.getHashValueSerializer());

        var stringTemplate = config.stringRedisTemplate(factory);
        assertSame(factory, stringTemplate.getConnectionFactory());

        assertNotNull(config.configurationBuilderCustomizer());
        assertNotNull(config.cacheManager(factory));
    }
}
