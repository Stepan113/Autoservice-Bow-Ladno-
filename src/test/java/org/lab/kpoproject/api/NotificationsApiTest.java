package org.lab.kpoproject.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.EmailNotification;
import org.lab.kpoproject.entity.Role;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NotificationsApiTest extends FastApiTest {

    private static final String NOTIFICATIONS = ADMIN + "/notifications";
    private static final String BODY = """
            {"userIds":["%s","%s"],"subject":"Schedule","body":"New hours"}
            """;

    @Test
    void listsRecipientsAndQueuesOneJobForDistinctUsers() throws Exception {
        final var first = createAccount(Role.USER);
        final var second = createAccount(Role.USER);
        final String admin = token(createAccount(Role.ADMIN));
        mvc.perform(bearer(get(NOTIFICATIONS + "/recipients"), token(first)))
                .andExpect(status().isForbidden());
        final String recipients = mvc.perform(bearer(
                        get(NOTIFICATIONS + "/recipients")
                                .param("size", "100"), admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        final List<String> ids = JsonPath.read(recipients, "$.content[*].id");
        assertThat(ids).contains(first.getId(), second.getId());
        mvc.perform(bearer(json(post(NOTIFICATIONS),
                        BODY.formatted(first.getId(), second.getId())), admin))
                .andExpect(status().isAccepted());

        final var message = ArgumentCaptor.forClass(EmailNotification.class);
        verify(publisher).publish(message.capture());
        assertThat(message.getValue().recipients())
                .containsExactlyInAnyOrder(first.getEmail(), second.getEmail());
        assertThat(message.getValue().body()).isEqualTo("New hours");
    }

    @Test
    void rejectsUnknownRecipientsBeforePublishing() throws Exception {
        final var user = createAccount(Role.USER);
        final String admin = token(createAccount(Role.ADMIN));
        mvc.perform(bearer(json(post(NOTIFICATIONS),
                        BODY.formatted(user.getId(), "missing")), admin))
                .andExpect(status().isNotFound());
        verifyNoInteractions(publisher);
    }

    @Test
    void returnsUnavailableWhenBrokerDoesNotAcceptTheJob() throws Exception {
        final var user = createAccount(Role.USER);
        final String admin = token(createAccount(Role.ADMIN));
        doThrow(new AmqpException("Broker unavailable")).when(publisher)
                .publish(any(EmailNotification.class));
        mvc.perform(bearer(json(post(NOTIFICATIONS),
                        BODY.formatted(user.getId(), user.getId())), admin))
                .andExpect(status().isServiceUnavailable());
    }
}
