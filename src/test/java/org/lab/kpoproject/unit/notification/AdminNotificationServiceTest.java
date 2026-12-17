package org.lab.kpoproject.unit.notification;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.EmailNotification;
import org.lab.kpoproject.dto.notification.NotificationInput;
import org.lab.kpoproject.dto.notification.NotificationRecipient;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.repository.UserRepository;
import org.lab.kpoproject.service.notification.AdminNotificationService;
import org.lab.kpoproject.service.notification.NotificationPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminNotificationServiceTest {

    private static final String RECIPIENT = "customer-id";
    private static final String EMAIL = "customer@example.test";
    private static final String SUBJECT = "Service schedule";
    private static final String BODY = "New opening hours";

    private final UserRepository users = mock(UserRepository.class);
    private final NotificationPublisher publisher =
            mock(NotificationPublisher.class);
    private final AdminNotificationService service =
            new AdminNotificationService(users, publisher);

    @Test
    void duplicateUserIdsProduceOneRecipient() {
        when(users.findAllByIdInAndRole(Set.of(RECIPIENT), Role.USER))
                .thenReturn(List.of(recipient()));

        service.send(input(RECIPIENT, RECIPIENT));

        verify(publisher).publish(new EmailNotification(
                List.of(EMAIL), SUBJECT, BODY));
    }

    @Test
    void mixedValidAndMissingIdsDoNotPublishPartialMail() {
        final var ids = Set.of(RECIPIENT, "missing");
        when(users.findAllByIdInAndRole(ids, Role.USER))
                .thenReturn(List.of(recipient()));
        final var request = input(RECIPIENT, "missing");

        assertThatThrownBy(() -> service.send(request))
                .isInstanceOf(EntityNotFoundException.class);
        verifyNoInteractions(publisher);
    }

    @Test
    void recipientPageSelectsOnlyCustomerRoleAndExposesContactFields() {
        final var paging = PageRequest.of(0, 10);
        when(users.findAllByRoleOrderByFioAscIdAsc(Role.USER, paging))
                .thenReturn(new PageImpl<>(List.of(recipient()), paging, 1));

        final var result = service.getRecipients(0, 10);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result).containsExactly(
                new NotificationRecipient(RECIPIENT, "Customer", EMAIL));
    }

    private NotificationInput input(final String... ids) {
        final var input = new NotificationInput();
        input.setUserIds(List.of(ids));
        input.setSubject(SUBJECT);
        input.setBody(BODY);
        return input;
    }

    private User recipient() {
        final User user = new User();
        user.setId(RECIPIENT);
        user.setEmail(EMAIL);
        user.setFio("Customer");
        return user;
    }
}
