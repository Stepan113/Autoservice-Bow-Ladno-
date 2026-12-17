package org.lab.kpoproject.unit.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.user.ChangePasswordRequest;
import org.lab.kpoproject.dto.user.UpdateUserRequest;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.EmailAlreadyExistsException;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.lab.kpoproject.mapper.UserMapper;
import org.lab.kpoproject.repository.UserRepository;
import org.lab.kpoproject.service.user.UserProfileService;
import org.lab.kpoproject.utils.redis.RedisUtils;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UserProfileServiceTest {

    private static final String ID = "customer-id";
    private static final String EMAIL = "original@example.test";
    private static final String NEW_EMAIL = "new@example.test";
    private static final long VERSION = 6L;

    private final UserRepository users = mock(UserRepository.class);
    private final UserMapper mapper = mock(UserMapper.class);
    private final RedisUtils redis = mock(RedisUtils.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);
    private final UserProfileService service =
            new UserProfileService(users, mapper, redis, passwords);
    private final User current = account(VERSION);

    @BeforeEach
    void loadCurrentAccount() {
        when(users.findForUpdate(ID)).thenReturn(Optional.of(current));
    }

    @Test
    void nameChangeKeepsCurrentSession() {
        final var input = update(EMAIL);
        service.updateProfile(account(VERSION), input);

        assertThat(current.getAuthVersion()).isEqualTo(VERSION);
        verify(mapper).update(input, current);
        verify(users, never()).findByEmail(EMAIL);
        verifyNoInteractions(redis);
    }

    @Test
    void emailChangeFlushesBeforeRevokingOldVersion() {
        final var input = update(NEW_EMAIL);
        service.updateProfile(account(VERSION), input);

        assertThat(current.getAuthVersion()).isEqualTo(VERSION + 1);
        final var order = inOrder(mapper, users, redis);
        order.verify(mapper).update(input, current);
        order.verify(users).flush();
        order.verify(redis).delete(ID, VERSION);
    }

    @Test
    void duplicateEmailKeepsCurrentSession() {
        final var input = update(NEW_EMAIL);
        when(users.findByEmail(NEW_EMAIL)).thenReturn(Optional.of(new User()));

        assertThatThrownBy(() -> service.updateProfile(account(VERSION), input))
                .isInstanceOf(EmailAlreadyExistsException.class);
        assertThat(current.getAuthVersion()).isEqualTo(VERSION);
        verifyNoInteractions(mapper, redis);
    }

    @Test
    void staleIdentityCannotDeleteProfile() {
        assertThatThrownBy(() -> service.deleteProfile(account(VERSION - 1)))
                .isInstanceOf(TokenIsntValidException.class);

        verify(users, never()).delete(current);
        verifyNoInteractions(redis);
    }

    @Test
    void accountDeletionFlushesBeforeRevokingSession() {
        service.deleteProfile(account(VERSION));

        final var order = inOrder(users, redis);
        order.verify(users).delete(current);
        order.verify(users).flush();
        order.verify(redis).delete(ID, VERSION);
    }

    @Test
    void wrongCurrentPasswordDoesNotChangeStoredCredentials() {
        final var input = changePasswordInput();

        final User principal = account(VERSION);
        assertThatThrownBy(() -> service.changePassword(principal, input))
                .isInstanceOf(BadCredentialsException.class);
        assertThat(current.getPassword()).isEqualTo("old-hash");
        assertThat(current.getAuthVersion()).isEqualTo(VERSION);
        verify(passwords, never()).encode(input.getNewPassword());
        verifyNoInteractions(redis);
    }

    @Test
    void correctPasswordStoresEncodedValueAndRevokesSession() {
        final var input = changePasswordInput();
        when(passwords.matches("old-password", "old-hash")).thenReturn(true);
        when(passwords.encode("new-password")).thenReturn("new-hash");

        service.changePassword(account(VERSION), input);

        assertThat(current.getPassword()).isEqualTo("new-hash");
        assertThat(current.getAuthVersion()).isEqualTo(VERSION + 1);
        verify(redis).delete(ID, VERSION);
    }

    private User account(final long version) {
        final User user = new User();
        user.setId(ID);
        user.setEmail(EMAIL);
        user.setAuthVersion(version);
        user.setPassword("old-hash");
        return user;
    }

    private UpdateUserRequest update(final String email) {
        final var request = new UpdateUserRequest();
        request.setEmail(email);
        request.setFio("Updated Name");
        return request;
    }

    private ChangePasswordRequest changePasswordInput() {
        final var request = new ChangePasswordRequest();
        request.setCurrentPassword("old-password");
        request.setNewPassword("new-password");
        return request;
    }
}
