package org.lab.kpoproject.utils.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.TypeToken;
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
        accessTokenLifetime = Duration.ofMinutes(accessMinutes).toMillis();
        refreshTokenLifetime = Duration.ofMinutes(refreshMinutes).toMillis();
    }

    public String generateToken(
            final String email,
            final Role role,
            final TypeToken typeToken) {
        final long now = System.currentTimeMillis();
        final long lifetime = switch (typeToken) {
            case ACCESS -> accessTokenLifetime;
            case REFRESH -> refreshTokenLifetime;
        };
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(email)
                .claim("role", role.getRole())
                .claim("type", typeToken.name())
                .issuedAt(new Date(now))
                .expiration(new Date(now + lifetime))
                .signWith(secretKey)
                .compact();
    }

    public boolean validateToken(final String token) {
        getClaims(token);
        return true;
    }

    public String getTypeToken(final String token) {
        final String type = getClaims(token).get("type", String.class);
        if (type == null) {
            throw new TokenIsntValidException("Missing token type");
        }
        return type;
    }

    public String getEmail(final String token) {
        final String email = getClaims(token).getSubject();
        if (email == null || email.isBlank()) {
            throw new TokenIsntValidException("Missing token subject");
        }
        return email;
    }

    public Date getExpirationDateFromToken(final String token) {
        return getClaims(token).getExpiration();
    }

    private Claims getClaims(final String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
