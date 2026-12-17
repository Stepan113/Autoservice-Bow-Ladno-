package org.lab.kpoproject.unit.notification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.lab.kpoproject.dto.EmailNotification;
import org.lab.kpoproject.entity.RepairRequestStatus;
import org.lab.kpoproject.event.RepairStatusChanged;
import org.lab.kpoproject.service.notification.NotificationPublisher;
import org.lab.kpoproject.service.notification.RepairStatusNotificationListener;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RepairStatusNotificationListenerTest {

    private static final String EMAIL = "customer@example.test";
    private static final String ID = "repair-id";

    private final NotificationPublisher publisher =
            mock(NotificationPublisher.class);
    private final RepairStatusNotificationListener listener =
            new RepairStatusNotificationListener(publisher);

    @ParameterizedTest
    @CsvSource({"NEW,Новая", "IN_PROGRESS,В работе", "COMPLETED,Завершена",
        "CANCELLED,Отменена"})
    void sendsLocalizedStatusToOwner(
            final RepairRequestStatus status, final String label) {
        listener.notifyOwner(new RepairStatusChanged(ID, EMAIL, status));

        final var message = ArgumentCaptor.forClass(EmailNotification.class);
        verify(publisher).publish(message.capture());
        assertThat(message.getValue().recipients()).containsExactly(EMAIL);
        assertThat(message.getValue().body()).contains(ID, label);
    }

    @Test
    void brokerFailureDoesNotEscapeAfterCommitListener() {
        doThrow(new AmqpException("Broker unavailable")).when(publisher)
                .publish(any(EmailNotification.class));
        final var event = new RepairStatusChanged(
                ID, EMAIL, RepairRequestStatus.IN_PROGRESS);

        assertThatCode(() -> listener.notifyOwner(event))
                .doesNotThrowAnyException();
    }
}
