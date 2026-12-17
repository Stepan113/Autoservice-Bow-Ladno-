package org.lab.kpoproject.unit.notification;

import org.junit.jupiter.api.Test;
import org.lab.kpoproject.config.NotificationQueueConfig;
import org.lab.kpoproject.dto.EmailNotification;
import org.lab.kpoproject.dto.report.OrdersReportEmail;
import org.lab.kpoproject.service.notification.NotificationPublisher;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

class NotificationPublisherTest {

    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final NotificationPublisher publisher =
            new NotificationPublisher(rabbit);
    private final EmailNotification message = new EmailNotification(
            List.of("customer@example.test"), "Test subject", "Test notice");

    @Test
    void acceptsConfirmedNotificationWithoutReturn() {
        respond(NotificationQueueConfig.QUEUE, message, correlation ->
                correlation.getFuture().complete(
                        new CorrelationData.Confirm(true, null)));

        assertThatCode(() -> publisher.publish(message))
                .doesNotThrowAnyException();
    }

    @Test
    void sendsConfirmedReportToItsOwnQueue() {
        final var report = new OrdersReportEmail("customer@example.test",
                new byte[]{1, 2, 3});
        respond(NotificationQueueConfig.REPORT_QUEUE, report, correlation ->
                correlation.getFuture().complete(
                        new CorrelationData.Confirm(true, null)));

        assertThatCode(() -> publisher.publish(report))
                .doesNotThrowAnyException();
    }

    @Test
    void propagatesBrokerRejection() {
        respond(NotificationQueueConfig.QUEUE, message, correlation ->
                correlation.getFuture().complete(
                        new CorrelationData.Confirm(false, "rejected")));

        assertThatThrownBy(() -> publisher.publish(message))
                .isInstanceOf(AmqpException.class);
    }

    @Test
    void anUnroutableMessageFailsEvenWithPositiveConfirm() {
        respond(NotificationQueueConfig.QUEUE, message, correlation -> {
            correlation.setReturned(mock(ReturnedMessage.class));
            correlation.getFuture().complete(
                    new CorrelationData.Confirm(true, null));
        });

        assertThatThrownBy(() -> publisher.publish(message))
                .isInstanceOf(AmqpException.class);
    }

    @Test
    void propagatesFailureOfConfirmationFuture() {
        final var timeout = new TimeoutException("Connection closed");
        respond(NotificationQueueConfig.QUEUE, message, correlation ->
                correlation.getFuture().completeExceptionally(timeout));

        assertThatThrownBy(() -> publisher.publish(message))
                .isInstanceOf(AmqpException.class)
                .hasRootCause(timeout);
    }

    @Test
    void preservesThreadInterruptDuringPublish() {
        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> publisher.publish(message))
                    .isInstanceOf(AmqpException.class)
                    .hasCauseInstanceOf(InterruptedException.class);
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        } finally {
            Thread.interrupted();
        }
    }

    private void respond(
            final String queue, final Object payload,
            final Consumer<CorrelationData> response) {
        doAnswer(call -> {
            response.accept(call.getArgument(3));
            return null;
        }).when(rabbit).convertAndSend(
                eq(""), eq(queue), eq(payload), any(CorrelationData.class));
    }
}
