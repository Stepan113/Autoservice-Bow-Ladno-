package org.lab.kpoproject.api;

import org.junit.jupiter.api.BeforeEach;
import org.lab.kpoproject.exception.KeyNotFoundException;
import org.lab.kpoproject.service.notification.EmailService;
import org.lab.kpoproject.service.notification.NotificationPublisher;
import org.lab.kpoproject.utils.redis.RedisUtils;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("fast-test")
abstract class FastApiTest extends ApiTestSupport {

    @MockitoBean
    protected NotificationPublisher publisher;

    @MockitoBean
    protected EmailService emailService;

    @MockitoBean
    private RedisUtils redis;

    @BeforeEach
    void simulateRefreshStorage() {
        final Map<String, String> saved = new HashMap<>();
        doAnswer(call -> {
            saved.put(sessionKey(call.getArgument(0), call.getArgument(1)),
                    call.getArgument(2));
            return null;
        }).when(redis).save(anyString(), anyLong(), anyString());
        when(redis.get(anyString(), anyLong())).thenAnswer(call -> {
            final var key = sessionKey(
                    call.getArgument(0), call.getArgument(1));
            if (!saved.containsKey(key)) {
                throw new KeyNotFoundException("Missing session");
            }
            return saved.get(key);
        });
        doAnswer(call -> {
            saved.remove(sessionKey(call.getArgument(0), call.getArgument(1)));
            return null;
        }).when(redis).delete(anyString(), anyLong());
    }

    private String sessionKey(final String id, final long version) {
        return id + ":" + version;
    }
}
