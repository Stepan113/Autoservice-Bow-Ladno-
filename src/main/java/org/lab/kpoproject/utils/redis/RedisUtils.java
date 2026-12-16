package org.lab.kpoproject.utils.redis;

import org.lab.kpoproject.exception.KeyNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RedisUtils {
    private static final String PREFIX = "refresh_token:user:";
    private final StringRedisTemplate template;

    @Value("${jwt.refreshTokenLifetime}")
    private int ttl;

    public RedisUtils(final StringRedisTemplate template) {
        this.template = template;
    }

    public void save(
            final String userId, final long version, final String token) {
        template.opsForValue().set(
                key(userId, version), token, Duration.ofMinutes(ttl));
    }

    public String get(final String userId, final long version) {
        final String token = template.opsForValue().get(key(userId, version));
        if (token == null) {
            throw new KeyNotFoundException("Refresh token not found");
        }
        return token;
    }

    public void delete(final String userId, final long version) {
        template.delete(key(userId, version));
    }

    private String key(final String userId, final long version) {
        return PREFIX + userId + ":" + version;
    }
}
