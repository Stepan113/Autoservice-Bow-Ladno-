package org.lab.kpoproject.unit.auth;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.TypeToken;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.lab.kpoproject.utils.jwt.JwtUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilsTest {

    private static final String SECRET =
            "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=";
    private static final String EMAIL = "customer@example.test";
    private final JwtUtils tokens = new JwtUtils(SECRET, 5, 120);

    @ParameterizedTest
    @CsvSource({"ACCESS, 5", "REFRESH, 120"})
    void generatesTypedTokensWithOwnerVersionAndLifetime(
            final TypeToken type, final int minutes) {
        final User owner = account("customer-1", 3);
        final var claims = tokens.readToken(tokens.generateToken(owner, type),
                type);

        assertThat(claims.getSubject()).isEqualTo(EMAIL);
        assertThat(claims.get("userId", String.class)).isEqualTo("customer-1");
        assertThat(claims.get("authVersion", Long.class)).isEqualTo(3L);
        assertThat(claims.get("role", String.class)).isEqualTo("ROLE_ADMIN");
        assertThat(claims.get("type", String.class)).isEqualTo(type.name());
        assertThat(Duration.between(claims.getIssuedAt().toInstant(),
                claims.getExpiration().toInstant()))
                .isEqualTo(Duration.ofMinutes(minutes));
        tokens.requireCurrentUser(claims, owner);
    }

    @Test
    void rejectsRefreshTokenOnTheAccessPath() {
        final User owner = account("customer-1", 1);
        final String refresh = tokens.generateToken(owner, TypeToken.REFRESH);

        assertThatThrownBy(() -> tokens.readToken(refresh, TypeToken.ACCESS))
                .isInstanceOf(TokenIsntValidException.class);
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() {
        final byte[] otherKey = new byte[32];
        final var other = new JwtUtils(
                Base64.getEncoder().encodeToString(otherKey), 5, 120);
        final String access = other.generateToken(
                account("customer-1", 1), TypeToken.ACCESS);

        assertThatThrownBy(() -> tokens.readToken(access, TypeToken.ACCESS))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsExpiredAccessToken() {
        final var key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(SECRET));
        final String expired = Jwts.builder()
                .subject(EMAIL)
                .claim("type", TypeToken.ACCESS.name())
                .expiration(Date.from(Instant.EPOCH))
                .signWith(key)
                .compact();

        assertThatThrownBy(() -> tokens.readToken(expired, TypeToken.ACCESS))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void rejectsTokenWithMissingSubject() {
        final User owner = account("customer-1", 1);
        owner.setEmail(null);
        final String access = tokens.generateToken(owner, TypeToken.ACCESS);

        assertThatThrownBy(() -> tokens.readToken(access, TypeToken.ACCESS))
                .isInstanceOf(TokenIsntValidException.class);
    }

    @ParameterizedTest
    @CsvSource({"customer-1, 2", "replacement, 1"})
    void rejectsPreviousVersionOrReregisteredAccount(
            final String id, final long version) {
        final String access = tokens.generateToken(
                account("customer-1", 1), TypeToken.ACCESS);
        final var claims = tokens.readToken(access, TypeToken.ACCESS);
        final User current = account(id, version);

        assertThatThrownBy(() -> tokens.requireCurrentUser(claims, current))
                .isInstanceOf(TokenIsntValidException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-base64", "YQ==", ""})
    void rejectsInvalidKeys(final String key) {
        assertThatThrownBy(() -> new JwtUtils(key, 5, 120))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({"0, 120", "5, 0", "-1, 120", "5, -1"})
    void rejectsNonPositiveLifetimes(final long access, final long refresh) {
        assertThatThrownBy(() -> new JwtUtils(SECRET, access, refresh))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private User account(final String id, final long version) {
        final User user = new User();
        user.setId(id);
        user.setEmail(EMAIL);
        user.setAuthVersion(version);
        user.setRole(Role.ADMIN);
        return user;
    }
}
