package org.lab.kpoproject.unit.auth;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.config.AdminBootstrap;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.repository.UserRepository;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminBootstrapTest {

    private static final String EMAIL = "root@example.test";
    private static final String PASSWORD = "BootstrapPassword!";
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);

    @Test
    void createsInitialAdminWithEncodedPassword() {
        when(passwords.encode(PASSWORD)).thenReturn("hash");

        bootstrap(EMAIL, PASSWORD);

        final var account = ArgumentCaptor.forClass(User.class);
        verify(users).save(account.capture());
        assertThat(account.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(account.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(account.getValue().getPassword()).isEqualTo("hash");
    }

    @Test
    void keepsExistingAdminWithoutChangingCredentials() {
        when(users.existsByRole(Role.ADMIN)).thenReturn(true);

        bootstrap(EMAIL, PASSWORD);

        verify(users, never()).save(any(User.class));
        verifyNoInteractions(passwords);
    }

    @Test
    void refusesToPromoteAnExistingCustomer() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(new User()));

        assertThatThrownBy(() -> bootstrap(EMAIL, PASSWORD))
                .isInstanceOf(IllegalStateException.class);
        verify(users, never()).save(any(User.class));
        verifyNoInteractions(passwords);
    }

    @Test
    void rejectsInvalidInitialCredentialsBeforeSaving() {
        assertThatThrownBy(() -> bootstrap("invalid email", "short"))
                .isInstanceOf(IllegalStateException.class);

        verify(users, never()).save(any(User.class));
        verifyNoInteractions(passwords);
    }

    private void bootstrap(final String email, final String password) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            new AdminBootstrap(users, passwords, factory.getValidator(),
                    email, password, "Initial Admin")
                    .run(new DefaultApplicationArguments());
        }
    }
}
