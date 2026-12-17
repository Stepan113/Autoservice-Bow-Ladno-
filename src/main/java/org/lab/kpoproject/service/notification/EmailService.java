package org.lab.kpoproject.service.notification;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.lab.kpoproject.dto.EmailNotification;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Service
public class EmailService {

    private static final String ADMIN_TEMPLATE =
            "templates/email/new-admin.html";
    private static final String NOTIFICATION_TEMPLATE =
            "templates/email/notification.html";

    private final JavaMailSender mailSender;
    private final String sender;

    public EmailService(
            final JavaMailSender mailSender,
            @Value("${spring.mail.username}") final String sender) {
        this.mailSender = mailSender;
        this.sender = sender;
    }

    public void sendNewAdminCredentials(
            final String email,
            final String fio,
            final String password) {
        try {
            final MimeMessage message = mailSender.createMimeMessage();
            final MimeMessageHelper helper = createMessageHelper(message);
            helper.setTo(email);
            helper.setSubject(
                    "Доступ администратора — K-pop Project");
            helper.setText(createAdminEmail(fio, email, password), true);

            mailSender.send(message);
        } catch (MessagingException | IOException e) {
            throw new MailSendException(
                    "Не удалось отправить письмо " +
                            "новому администратору",
                    e);
        }
    }

    public void sendNotification(final EmailNotification notification) {
        try {
            final MimeMessage message = mailSender.createMimeMessage();
            final MimeMessageHelper helper = createMessageHelper(message);
            if (notification.recipients().size() == 1) {
                helper.setTo(notification.recipients().get(0));
            } else {
                helper.setBcc(notification.recipients().toArray(String[]::new));
            }
            helper.setSubject(notification.subject());
            final String template = readTemplate(NOTIFICATION_TEMPLATE);
            final String body = HtmlUtils.htmlEscape(notification.body());
            helper.setText(template.replace("{{body}}", body), true);
            mailSender.send(message);
        } catch (MessagingException | IOException e) {
            throw new MailSendException(
                    "Не удалось отправить уведомление", e);
        }
    }

    private MimeMessageHelper createMessageHelper(final MimeMessage message)
            throws MessagingException {
        final MimeMessageHelper helper = new MimeMessageHelper(
                message, false, StandardCharsets.UTF_8.name());
        helper.setFrom(sender);
        return helper;
    }

    private String createAdminEmail(
            final String fio,
            final String email,
            final String password) throws IOException {
        return readTemplate(ADMIN_TEMPLATE)
                .replace("{{fio}}", HtmlUtils.htmlEscape(fio))
                .replace("{{email}}", HtmlUtils.htmlEscape(email))
                .replace("{{password}}", HtmlUtils.htmlEscape(password));
    }

    private String readTemplate(final String path) throws IOException {
        return new ClassPathResource(path).getContentAsString(
                StandardCharsets.UTF_8);
    }
}
