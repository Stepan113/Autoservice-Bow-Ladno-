package org.lab.kpoproject.utils.jwt;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.lab.kpoproject.entity.TypeToken;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.lab.kpoproject.service.UserDetailService;
import org.lab.kpoproject.utils.SecurityResponseWriter;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtFilter extends OncePerRequestFilter {

    private final UserDetailService service;
    private final JwtUtils utils;
    private final SecurityResponseWriter writer;

    public JwtFilter(
            final UserDetailService service,
            final JwtUtils utils,
            final SecurityResponseWriter writer) {
        this.service = service;
        this.utils = utils;
        this.writer = writer;
    }

    @Override
    protected void doFilterInternal(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final FilterChain filterChain)
            throws ServletException, IOException {
        final String token = getToken(request);
        if (token != null) {
            try {
                authenticate(token);
            } catch (JwtException | TokenIsntValidException |
                     UsernameNotFoundException | IllegalArgumentException e) {
                SecurityContextHolder.clearContext();
                writer.write(response, HttpStatus.UNAUTHORIZED,
                        "Токен недействителен или просрочен");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private void authenticate(final String token) {
        if (!TypeToken.ACCESS.name().equals(utils.getTypeToken(token))) {
            throw new TokenIsntValidException("Expected an access token");
        }
        final UserDetails user = service.loadUserByUsername(
                utils.getEmail(token));
        final var auth = new UsernamePasswordAuthenticationToken(
                user, null, user.getAuthorities());
        auth.setDetails(user);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private String getToken(final HttpServletRequest request) {
        final String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
