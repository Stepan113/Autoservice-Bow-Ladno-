package org.lab.kpoproject.service.notification;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.dto.EmailNotification;
import org.lab.kpoproject.dto.notification.NotificationInput;
import org.lab.kpoproject.dto.notification.NotificationRecipient;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.repository.UserRepository;
import org.lab.kpoproject.utils.Pagination;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminNotificationService {

    private final UserRepository users;
    private final NotificationPublisher publisher;

    public Page<NotificationRecipient> getRecipients(
            final int page, final int size) {
        return users.findAllByRoleOrderByFioAscIdAsc(
                        Role.USER, Pagination.of(page, size))
                .map(user -> new NotificationRecipient(
                        user.getId(), user.getFio(), user.getEmail()));
    }

    public void send(final NotificationInput input) {
        final Set<String> ids = Set.copyOf(input.getUserIds());
        final var recipients = users.findAllByIdInAndRole(ids, Role.USER);
        if (recipients.size() != ids.size()) {
            throw new EntityNotFoundException("Получатель не найден");
        }
        final var addresses = recipients.stream().map(User::getEmail).toList();
        publisher.publish(new EmailNotification(
                addresses, input.getSubject(), input.getBody()));
    }
}
