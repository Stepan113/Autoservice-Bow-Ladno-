package org.lab.kpoproject.unit.auth;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.entity.TypeToken;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.lab.kpoproject.service.user.UserDetailService;
import org.lab.kpoproject.utils.SecurityResponseWriter;
import org.lab.kpoproject.utils.jwt.JwtFilter;
import org.lab.kpoproject.utils.jwt.JwtUtils;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class JwtFilterTest {

    private static final String EMAIL = "customer@example.test";
    private static final String AUTHORIZATION = "Authorization";

    private final JwtUtils tokens = mock(JwtUtils.class);
    private final UserDetailService users = mock(UserDetailService.class);
    private final SecurityResponseWriter writer =
            mock(SecurityResponseWriter.class);
    private final JwtFilter filter = new JwtFilter(users, tokens, writer);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response =
            new MockHttpServletResponse();
    private final FilterChain chain = mock(FilterChain.class);

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void ignoresHeaderWithDifferentAuthenticationScheme() throws Exception {
        request.addHeader(AUTHORIZATION, "Basic credentials");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verifyNoInteractions(tokens, users, writer);
    }

    @Test
    void exposesCurrentUserAsAuthenticatedPrincipal() throws Exception {
        final Claims claims = mock(Claims.class);
        final User owner = new User();
        request.addHeader(AUTHORIZATION, "Bearer access");
        when(tokens.readToken("access", TypeToken.ACCESS)).thenReturn(claims);
        when(claims.getSubject()).thenReturn(EMAIL);
        when(users.loadUserByUsername(EMAIL)).thenReturn(owner);

        filter.doFilter(request, response, chain);

        verify(tokens).requireCurrentUser(claims, owner);
        verify(chain).doFilter(request, response);
        final var authentication =
                SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getPrincipal()).isSameAs(owner);
    }

    @Test
    void invalidTokenClearsAuthenticationAndStopsChain() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new User(), null));
        request.addHeader(AUTHORIZATION, "Bearer invalid");
        when(tokens.readToken("invalid", TypeToken.ACCESS))
                .thenThrow(new TokenIsntValidException("Bad token"));

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication())
                .isNull();
        verify(writer).write(eq(response), eq(HttpStatus.UNAUTHORIZED),
                anyString());
        verifyNoInteractions(chain, users);
    }
}
