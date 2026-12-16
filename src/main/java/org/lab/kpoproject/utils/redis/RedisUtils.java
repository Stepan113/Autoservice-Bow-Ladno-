package org.lab.kpoproject.utils.redis;

import org.lab.kpoproject.exception.KeyNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RedisUtils {
    private static final String PREFIX = "refresh_token: ";
    private final StringRedisTemplate template;

    @Value("${jwt.refreshTokenLifetime}")
    private int ttl;

    public RedisUtils(final StringRedisTemplate template) {
        this.template = template;
    }

    public boolean add(final String email, final String token) {
        final String key = PREFIX + email;
        return Boolean.TRUE.equals(template.opsForValue()
                .setIfAbsent(key, token, Duration.ofMinutes(ttl)));
    }

    public void save(final String email, final String token) {
        template.opsForValue().set(
                PREFIX + email, token, Duration.ofMinutes(ttl));
    }

    public String get(final String email) {
        final String key = PREFIX + email;
        final String token = template.opsForValue().get(key);
        if (token != null) {
            return token;
        }
        throw new KeyNotFoundException("Ключ с email = " +
                email + " не найден");
    }

    public boolean update(final String key, final String value) {
        final String newKey = PREFIX + key;
        return Boolean.TRUE.equals(template.opsForValue()
                .setIfPresent(newKey, value, Duration.ofMinutes(ttl)));
    }

    public boolean exist(final String email) {
        return Boolean.TRUE.equals(template.hasKey(PREFIX + email));
    }

    public boolean delete(final String email) {
        final String key = PREFIX + email;
        return Boolean.TRUE.equals(template.delete(key));
    }

}
