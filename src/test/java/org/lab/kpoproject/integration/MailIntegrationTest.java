package org.lab.kpoproject.integration;

import com.jayway.jsonpath.JsonPath;
import jakarta.mail.Multipart;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.EmailNotification;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.service.notification.NotificationPublisher;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MailIntegrationTest extends IntegrationApiTest {

    private static final String REPORT = ADMIN + "/reports/orders";

    @Value("${TEST_MAILPIT_URL}")
    private String mailpitUrl;

    @Autowired
    private NotificationPublisher publisher;

    @Autowired
    private RabbitTemplate rabbit;

    @Test
    void sendsStatusEmailAfterDatabaseCommit() throws Exception {
        final var owner = createAccount(Role.USER);
        final String admin = token(createAccount(Role.ADMIN));
        final String id = createRepair(token(owner));
        mvc.perform(bearer(json(put(ADMIN_REQUESTS + "/{id}", id), """
                        {"vehicle":"Lada Vesta","description":"In the garage",
                         "status":"IN_PROGRESS"}
                        """), admin))
                .andExpect(status().isOk());
        final var email = new MailpitInbox(mailpitUrl)
                .awaitMessage(owner.getEmail());
        assertThat(email.getSubject()).isEqualTo("Статус заявки изменён");
        assertThat(email.getContent().toString()).contains(id, "В работе");
    }

    @Test
    void deliversDownloadedCsvAsSmtpAttachment() throws Exception {
        final String admin = token(createAccount(Role.ADMIN));
        final String recipient = uniqueEmail();
        final byte[] expected = mvc.perform(bearer(get(REPORT), admin))
                .andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsByteArray();
        mvc.perform(bearer(json(post(REPORT + "/email"), """
                        {"email":"%s"}
                        """.formatted(recipient)), admin))
                .andExpect(status().isAccepted());

        final var mail = new MailpitInbox(mailpitUrl).awaitMessage(recipient);
        final Multipart content = (Multipart) mail.getContent();
        final var attachment = content.getBodyPart(1);
        assertThat(attachment.getFileName()).isEqualTo("orders-report.csv");
        try (var bytes = attachment.getInputStream()) {
            assertThat(bytes.readAllBytes()).isEqualTo(expected);
        }
    }

    @Test
    void deadLettersAnUndeliverableNotification() {
        final var invalid = new EmailNotification(
                List.of("broken@"), "Undeliverable", "Invalid address");
        publisher.publish(invalid);

        final var failed = rabbit.receive(
                "email.notifications.failed", 20_000);
        assertThat(failed).isNotNull();
        assertThat(failed.getMessageProperties().getXDeathHeader())
                .singleElement().satisfies(death ->
                        assertThat(death.get("reason")).isEqualTo("rejected"));
        final String body = new String(
                failed.getBody(), StandardCharsets.UTF_8);
        final String subject = JsonPath.read(body, "$.subject");
        assertThat(subject).isEqualTo(invalid.subject());
    }
}
