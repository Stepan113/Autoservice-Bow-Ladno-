package org.lab.kpoproject.unit.auth;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.lab.kpoproject.dto.auth.SignInRequest;
import org.lab.kpoproject.dto.auth.SignUpRequest;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.TypeToken;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.EmailAlreadyExistsException;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.lab.kpoproject.exception.TokenNotEqualsException;
import org.lab.kpoproject.repository.UserRepository;
import org.lab.kpoproject.service.user.UserService;
import org.lab.kpoproject.utils.RefreshCookie;
import org.lab.kpoproject.utils.jwt.JwtUtils;
import org.lab.kpoproject.utils.redis.RedisUtils;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private static final String EMAIL = "customer@example.test";
    private static final String ID = "customer-id";
    private static final String REFRESH = "refresh-token";
    private static final String ACCESS = "access-token";

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final AuthenticationManager authentication =
            mock(AuthenticationManager.class);
    private final JwtUtils tokens = mock(JwtUtils.class);
    private final RedisUtils redis = mock(RedisUtils.class);
    private final UserService service = new UserService(
            users, encoder, authentication, tokens, redis,
            new RefreshCookie(true));

    @Test
    void persistsNewAccountWithEncodedPassword() {
        final SignUpRequest request = signup();
        when(encoder.encode(request.getPassword())).thenReturn("hash");

        assertThat(service.registration(request)).isTrue();

        final var saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        final User user = saved.getValue();
        assertThat(user.getEmail()).isEqualTo(EMAIL);
        assertThat(user.getFio()).isEqualTo(request.getFio());
        assertThat(user.getRole()).isEqualTo(Role.USER);
        assertThat(user.getPassword()).isEqualTo("hash");
    }

    @Test
    void rejectsDuplicateRegistrationBeforeEncoding() {
        final SignUpRequest request = signup();
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(account()));

        assertThatThrownBy(() -> service.registration(request))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verifyNoInteractions(encoder);
    }

    @Test
    void successfulLoginStoresRefreshForCurrentVersion() {
        final var request = credentials();
        final User user = account();
        final var submitted = new UsernamePasswordAuthenticationToken(
                EMAIL, request.getPassword());
        when(authentication.authenticate(submitted)).thenReturn(
                UsernamePasswordAuthenticationToken.authenticated(
                        user, null, List.of()));
        when(tokens.generateToken(user, TypeToken.ACCESS)).thenReturn(ACCESS);
        when(tokens.generateToken(user, TypeToken.REFRESH)).thenReturn(REFRESH);

        final var result = service.login(request);

        assertThat(result.getAccessToken()).isEqualTo(ACCESS);
        assertThat(result.getCookie().getValue()).isEqualTo(REFRESH);
        verify(redis).save(ID, 4L, REFRESH);
    }

    @Test
    void failedAuthenticationDoesNotCreateTokensOrSession() {
        final var request = credentials();
        final var submitted = new UsernamePasswordAuthenticationToken(
                EMAIL, request.getPassword());
        when(authentication.authenticate(submitted))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> service.login(request))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(tokens, redis);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsMissingRefreshTokenBeforeParsing(final String refresh) {
        assertThatThrownBy(() -> service.reload(refresh))
                .isInstanceOf(TokenIsntValidException.class);
        verifyNoInteractions(tokens, users, redis);
    }

    @Test
    void refreshWithUnknownSubjectDoesNotReadRedis() {
        refreshClaims();

        assertThatThrownBy(() -> service.reload(REFRESH))
                .isInstanceOf(TokenIsntValidException.class);
        verifyNoInteractions(redis);
    }

    @Test
    void rejectsReplacedRefreshToken() {
        refreshClaims();
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(account()));
        when(redis.get(ID, 4L)).thenReturn("replacement-token");

        assertThatThrownBy(() -> service.reload(REFRESH))
                .isInstanceOf(TokenNotEqualsException.class);
    }

    @Test
    void reusesCurrentRefreshWithoutExtendingRedisSession() {
        final Claims claims = refreshClaims();
        final User user = account();
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(redis.get(ID, 4L)).thenReturn(REFRESH);
        when(tokens.generateToken(user, TypeToken.ACCESS)).thenReturn(ACCESS);

        final var result = service.reload(REFRESH);

        assertThat(result.getAccessToken()).isEqualTo(ACCESS);
        assertThat(result.getCookie().getValue()).isEqualTo(REFRESH);
        verify(tokens).requireCurrentUser(claims, user);
        verify(redis).get(ID, 4L);
        verifyNoMoreInteractions(redis);
    }

    private Claims refreshClaims() {
        final Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(EMAIL);
        when(tokens.readToken(REFRESH, TypeToken.REFRESH)).thenReturn(claims);
        return claims;
    }

    private User account() {
        final User user = new User();
        user.setId(ID);
        user.setEmail(EMAIL);
        user.setAuthVersion(4);
        return user;
    }

    private SignUpRequest signup() {
        final SignUpRequest request = new SignUpRequest();
        request.setEmail(EMAIL);
        request.setFio("Test Customer");
        request.setPassword("TestPassword!");
        return request;
    }

    private SignInRequest credentials() {
        final SignInRequest request = new SignInRequest();
        request.setEmail(EMAIL);
        request.setPassword("TestPassword!");
        return request;
    }
}
