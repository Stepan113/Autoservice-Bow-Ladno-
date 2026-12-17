package org.lab.kpoproject.unit.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.lab.kpoproject.exception.KeyNotFoundException;
import org.lab.kpoproject.utils.redis.RedisUtils;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisUtilsTest {

    private static final String KEY = "refresh_token:user:account-id:4";

    @Mock
    private StringRedisTemplate redis;

    @Mock
    private ValueOperations<String, String> values;

    private RedisUtils sessions;

    @BeforeEach
    void configureSessionTtl() {
        sessions = new RedisUtils(redis);
        ReflectionTestUtils.setField(sessions, "ttl", 45);
    }

    @Test
    void storesByAccountAndVersionWithConfiguredTtl() {
        when(redis.opsForValue()).thenReturn(values);

        sessions.save("account-id", 4, "refresh");

        verify(values).set(KEY, "refresh", Duration.ofMinutes(45));
    }

    @Test
    void readsOnlyRequestedVersion() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(KEY)).thenReturn("refresh");

        assertThat(sessions.get("account-id", 4)).isEqualTo("refresh");
        assertThatThrownBy(() -> sessions.get("account-id", 3))
                .isInstanceOf(KeyNotFoundException.class);
    }

    @Test
    void deletesOnlyRequestedVersion() {
        sessions.delete("account-id", 4);

        verify(redis).delete(KEY);
    }
}
