package org.lab.kpoproject.unit.notification;

import jakarta.mail.Message.RecipientType;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.EmailNotification;
import org.lab.kpoproject.dto.report.OrdersReportEmail;
import org.lab.kpoproject.service.notification.EmailService;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmailServiceTest {

    private static final String SENDER = "autoservice@example.test";
    private static final String FIRST = "first@example.test";
    private static final String SECOND = "second@example.test";

    private final JavaMailSender sender = mock(JavaMailSender.class);
    private final EmailService service = new EmailService(sender, SENDER);
    private final MimeMessage mail =
            new MimeMessage(Session.getInstance(new Properties()));

    @BeforeEach
    void prepareMessage() {
        when(sender.createMimeMessage()).thenReturn(mail);
    }

    @Test
    void multipleRecipientsAreHiddenAndBodyIsEscaped() throws Exception {
        service.sendNotification(new EmailNotification(
                List.of(FIRST, SECOND), "Schedule", "<b>Hours</b>"));

        assertThat(mail.getRecipients(RecipientType.TO)).isNull();
        assertThat(mail.getRecipients(RecipientType.BCC))
                .extracting(Object::toString).containsExactly(FIRST, SECOND);
        assertThat(mail.getContent().toString()).contains("&lt;b&gt;Hours")
                .doesNotContain("<b>Hours</b>");
        verify(sender).send(mail);
    }

    @Test
    void singleRecipientGoesInToHeader() throws Exception {
        service.sendNotification(new EmailNotification(
                List.of(FIRST), "Schedule", "New opening hours"));

        assertThat(mail.getRecipients(RecipientType.TO))
                .extracting(Object::toString).containsExactly(FIRST);
        assertThat(mail.getRecipients(RecipientType.BCC)).isNull();
        verify(sender).send(mail);
    }

    @Test
    void adminTemplateEscapesUserSuppliedNameAndPassword() throws Exception {
        service.sendNewAdminCredentials(FIRST, "<Admin>", "abc<&>!xyz");

        assertThat(mail.getContent().toString()).contains(
                "&lt;Admin&gt;", "abc&lt;&amp;&gt;!xyz", FIRST);
        verify(sender).send(mail);
    }

    @Test
    void reportUsesCsvAttachmentWithUnchangedBytes() throws Exception {
        final byte[] csv = "id,name\r\n1,Лада\r\n"
                .getBytes(StandardCharsets.UTF_8);
        service.sendOrdersReport(new OrdersReportEmail(FIRST, csv));

        final var body = (Multipart) mail.getContent();
        final var attachment = body.getBodyPart(1);
        assertThat(attachment.getFileName()).isEqualTo("orders-report.csv");
        try (var content = attachment.getInputStream()) {
            assertThat(content.readAllBytes()).isEqualTo(csv);
        }
        verify(sender).send(mail);
    }

    @Test
    void malformedAddressIsReportedAsMailFailure() {
        final var invalid = new EmailNotification(
                List.of("broken@"), "Schedule", "New opening hours");

        assertThatThrownBy(() -> service.sendNotification(invalid))
                .isInstanceOf(MailSendException.class);
        verify(sender, never()).send(mail);
    }
}
