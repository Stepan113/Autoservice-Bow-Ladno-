package org.lab.kpoproject.utils.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.lab.kpoproject.entity.TypeToken;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;

@Component
public class JwtUtils {

    private final SecretKey secretKey;
    private final JwtParser parser;
    private final long accessTokenLifetime;
    private final long refreshTokenLifetime;

    public JwtUtils(
            @Value("${jwt.secret:}") final String secret,
            @Value("${jwt.accessTokenLifetime}") final long accessMinutes,
            @Value("${jwt.refreshTokenLifetime}") final long refreshMinutes) {
        final byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "JWT_SECRET must be a Base64-encoded random key");
        }
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException(
                    "JWT_SECRET must contain at least 32 decoded bytes");
        }
        if (accessMinutes <= 0 || refreshMinutes <= 0) {
            throw new IllegalArgumentException(
                    "Token lifetimes must be positive minutes");
        }
        secretKey = Keys.hmacShaKeyFor(keyBytes);
        parser = Jwts.parser().verifyWith(secretKey).build();
        accessTokenLifetime = Duration.ofMinutes(accessMinutes).toMillis();
        refreshTokenLifetime = Duration.ofMinutes(refreshMinutes).toMillis();
    }

    public String generateToken(
            final User user,
            final TypeToken typeToken) {
        final long now = System.currentTimeMillis();
        final long lifetime = switch (typeToken) {
            case ACCESS -> accessTokenLifetime;
            case REFRESH -> refreshTokenLifetime;
        };
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("authVersion", user.getAuthVersion())
                .claim("role", user.getRole().getRole())
                .claim("type", typeToken.name())
                .issuedAt(new Date(now))
                .expiration(new Date(now + lifetime))
                .signWith(secretKey)
                .compact();
    }

    public Claims readToken(final String token, final TypeToken expectedType) {
        final Claims claims = parser.parseSignedClaims(token).getPayload();
        if (!expectedType.name().equals(claims.get("type", String.class))) {
            throw new TokenIsntValidException("Unexpected token type");
        }
        final String email = claims.getSubject();
        if (email == null || email.isBlank()) {
            throw new TokenIsntValidException("Missing token subject");
        }
        return claims;
    }

    public void requireCurrentUser(final Claims claims, final User user) {
        final String userId = claims.get("userId", String.class);
        final Long version = claims.get("authVersion", Long.class);
        if (!user.getId().equals(userId) || version == null ||
                user.getAuthVersion() != version) {
            throw new TokenIsntValidException("Token is no longer valid");
        }
    }
}
