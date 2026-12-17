package org.lab.kpoproject.service.notification;

import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.config.NotificationQueueConfig;
import org.lab.kpoproject.dto.EmailNotification;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
public class NotificationPublisher {

    private final RabbitTemplate rabbit;

    public void publish(final EmailNotification notification) {
        final CorrelationData correlation = new CorrelationData();
        rabbit.convertAndSend(
                "", NotificationQueueConfig.QUEUE, notification, correlation);
        try {
            final var confirm = correlation.getFuture().get(
                    5, TimeUnit.SECONDS);
            if (!confirm.ack() || correlation.getReturned() != null) {
                throw new AmqpException("RabbitMQ не принял уведомление");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AmqpException("Публикация уведомления прервана", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new AmqpException(
                    "Нет подтверждения публикации уведомления", e);
        }
    }
}
