package org.lab.kpoproject.unit.auth;

import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.user.NewAdminRequest;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.EmailAlreadyExistsException;
import org.lab.kpoproject.repository.UserRepository;
import org.lab.kpoproject.service.notification.EmailService;
import org.lab.kpoproject.service.user.AdminService;
import org.lab.kpoproject.utils.PasswordGenerator;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminServiceTest {

    private static final String EMAIL = "administrator@example.test";
    private static final String NAME = "New Admin";
    private static final String PASSWORD = "TemporaryPassword!";

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordGenerator passwords = mock(PasswordGenerator.class);
    private final EmailService mail = mock(EmailService.class);
    private final AdminService service =
            new AdminService(users, passwords, mail);

    @Test
    void storesHashAndSendsOriginalPasswordToNewAdmin() {
        prepareCreation();

        assertThat(service.createNewAdmin(input())).isTrue();

        final var saved = ArgumentCaptor.forClass(User.class);
        final var order = inOrder(users, mail);
        order.verify(users).save(saved.capture());
        order.verify(mail).sendNewAdminCredentials(EMAIL, NAME, PASSWORD);
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getValue().getPassword())
                .isEqualTo("encoded-password");
    }

    @Test
    void refusesDuplicateEmailBeforeGeneratingCredentials() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(new User()));

        assertThatThrownBy(() -> service.createNewAdmin(input()))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verifyNoInteractions(passwords, mail);
    }

    @Test
    void removesCreatedAccountWhenSmtpFails() {
        prepareCreation();
        final var failure = new MailSendException("SMTP unavailable");
        doThrow(failure).when(mail)
                .sendNewAdminCredentials(EMAIL, NAME, PASSWORD);

        assertThatThrownBy(() -> service.createNewAdmin(input()))
                .isSameAs(failure);
        final var saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        verify(users).delete(saved.getValue());
    }

    private void prepareCreation() {
        when(passwords.generate()).thenReturn(PASSWORD);
        when(passwords.encode(PASSWORD)).thenReturn("encoded-password");
        when(users.save(any(User.class)))
                .thenAnswer(call -> call.getArgument(0));
    }

    private NewAdminRequest input() {
        final var request = new NewAdminRequest();
        request.setEmail(EMAIL);
        request.setFio(NAME);
        return request;
    }
}
