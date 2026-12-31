package dev.hemk.urlshortener.link;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.junit.jupiter.api.Assertions.*;

class LinkCacheTest {

    private final StringRedisTemplate redis = Mockito.mock(StringRedisTemplate.class);
    private final LinkCache cache = new LinkCache(redis);

    @Test
    void aRedisFailureNeverReachesTheCaller() {
        Mockito.when(redis.opsForValue()).thenThrow(new RedisConnectionFailureException("redis is down"));

        assertEquals(Optional.empty(), cache.get("aaaaaaa"));
        assertDoesNotThrow(() -> cache.put("aaaaaaa", "https://example.com", Duration.ofHours(1)));
    }
}
