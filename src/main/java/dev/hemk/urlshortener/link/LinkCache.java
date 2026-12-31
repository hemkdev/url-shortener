package dev.hemk.urlshortener.link;

import java.time.Duration;
import java.util.Optional;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

// The cache is a shortcut: when Redis fails, the database still answers.
@Slf4j
@Component
public class LinkCache {

    private static final String PREFIX = "link:";

    private final StringRedisTemplate redis;

    public LinkCache(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public Optional<String> get(String code) {
        try {
            return Optional.ofNullable(redis.opsForValue().get(PREFIX + code));
        } catch (DataAccessException e) {
            log.warn("cache not read for code {}", code, e);
            return Optional.empty();
        }
    }

    public void put(String code, String url, Duration timeToLive) {
        try {
            redis.opsForValue().set(PREFIX + code, url, timeToLive);
        } catch (DataAccessException e) {
            log.warn("cache not written for code {}", code, e);
        }
    }
}
