package org.lab.kpoproject.service.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.lab.kpoproject.dto.EmailNotification;
import org.lab.kpoproject.event.RepairStatusChanged;
import org.springframework.amqp.AmqpException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class RepairStatusNotificationListener {

    private final NotificationPublisher publisher;

    @TransactionalEventListener
    public void notifyOwner(final RepairStatusChanged event) {
        final String status = switch (event.status()) {
            case NEW -> "Новая";
            case IN_PROGRESS -> "В работе";
            case COMPLETED -> "Завершена";
            case CANCELLED -> "Отменена";
        };
        final String body = "Статус заявки %s изменён на «%s»."
                .formatted(event.requestId(), status);
        try {
            publisher.publish(new EmailNotification(
                    List.of(event.email()), "Статус заявки изменён", body));
        } catch (AmqpException e) {
            log.warn("Не удалось поставить в очередь письмо по заявке {}",
                    event.requestId(), e);
        }
    }
}
