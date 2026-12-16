package org.lab.kpoproject.service;

import jakarta.servlet.http.Cookie;
import org.lab.kpoproject.dto.auth.ResponseToken;
import org.lab.kpoproject.dto.auth.SignInRequest;
import org.lab.kpoproject.dto.auth.SignUpRequest;
import org.lab.kpoproject.entity.TypeToken;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.EmailAlreadyExistsException;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.lab.kpoproject.exception.TokenNotEqualsException;
import org.lab.kpoproject.mapper.UserMapper;
import org.lab.kpoproject.repository.UserRepository;
import org.lab.kpoproject.utils.jwt.JwtUtils;
import org.lab.kpoproject.utils.redis.RedisUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository rep;
    private final UserMapper mapper;
    private final AuthenticationManager manager;
    private final JwtUtils utils;
    private final RedisUtils redisUtils;
    private final boolean cookieSecure;

    public UserService(
            final UserRepository rep,
            final UserMapper mapper,
            final AuthenticationManager manager,
            final JwtUtils utils,
            final RedisUtils redisUtils,
            @Value("${auth.cookie-secure:false}") final boolean cookieSecure) {
        this.rep = rep;
        this.mapper = mapper;
        this.manager = manager;
        this.utils = utils;
        this.redisUtils = redisUtils;
        this.cookieSecure = cookieSecure;
    }

    public boolean registration(final SignUpRequest signUp) {
        if (rep.findByEmail(signUp.getEmail()).isPresent()) {
            throw new EmailAlreadyExistsException();
        }
        final User user = mapper.toEntity(signUp);
        rep.save(user);
        return true;
    }

    public ResponseToken login(final SignInRequest request) {
        manager.authenticate(new UsernamePasswordAuthenticationToken(
                request.getEmail(), request.getPassword()));
        final User user = rep.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException(
                        "Invalid credentials"));
        final String accessToken = utils.generateToken(
                user.getEmail(), user.getRole(), TypeToken.ACCESS);
        final String refreshToken = utils.generateToken(
                user.getEmail(), user.getRole(), TypeToken.REFRESH);
        redisUtils.save(user.getEmail(), refreshToken);
        return new ResponseToken(accessToken, refreshCookie(refreshToken));
    }

    public ResponseToken reload(final String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new TokenIsntValidException("Missing refresh token");
        }
        if (!TypeToken.REFRESH.name().equals(
                utils.getTypeToken(refreshToken))) {
            throw new TokenIsntValidException("Expected a refresh token");
        }
        final String email = utils.getEmail(refreshToken);
        final String savedToken = redisUtils.get(email);
        if (!refreshToken.equals(savedToken)) {
            throw new TokenNotEqualsException("Refresh token mismatch");
        }
        final User user = rep.findByEmail(email).orElseThrow(() ->
                new TokenIsntValidException("Unknown token subject"));
        final String accessToken = utils.generateToken(
                email, user.getRole(), TypeToken.ACCESS);
        return new ResponseToken(accessToken, refreshCookie(refreshToken));
    }

    private Cookie refreshCookie(final String token) {
        final Cookie cookie = new Cookie("refresh_token", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/");
        cookie.setAttribute("SameSite", "Lax");
        return cookie;
    }
}
