package dev.hemk.urlshortener.link;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Without this, a missing REDIS_HOST stays as literal text and every cache call fails quietly.
@Component
class RequiredRedisHost {

    RequiredRedisHost(@Value("${spring.data.redis.host}") String host) {
    }
}
