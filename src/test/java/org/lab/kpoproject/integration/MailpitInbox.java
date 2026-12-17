package org.lab.kpoproject.integration;

import com.jayway.jsonpath.JsonPath;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.util.List;
import java.util.Properties;

import static org.awaitility.Awaitility.await;

final class MailpitInbox {

    private final RestClient client;

    MailpitInbox(final String baseUrl) {
        client = RestClient.create(baseUrl);
    }

    MimeMessage awaitMessage(final String email) throws Exception {
        final List<String> ids = await().atMost(Duration.ofSeconds(20))
                .until(() -> findMessageIds(email), found -> !found.isEmpty());
        final byte[] raw = client.get()
                .uri("/api/v1/message/{id}/raw", ids.get(0))
                .retrieve().body(byte[].class);
        return new MimeMessage(Session.getInstance(new Properties()),
                new ByteArrayInputStream(raw));
    }

    private List<String> findMessageIds(final String email) {
        final String messages = client.get()
                .uri("/api/v1/search?query={query}", "to:" + email)
                .retrieve().body(String.class);
        return JsonPath.read(messages, "$.messages[*].ID");
    }
}
