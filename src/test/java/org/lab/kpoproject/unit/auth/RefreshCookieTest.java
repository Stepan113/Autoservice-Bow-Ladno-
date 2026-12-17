package org.lab.kpoproject.unit.auth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.lab.kpoproject.utils.RefreshCookie;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshCookieTest {

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void preservesSecuritySettings(final boolean secure) {
        final var cookie = new RefreshCookie(secure).create("refresh-value");

        assertThat(cookie.getName()).isEqualTo(RefreshCookie.NAME);
        assertThat(cookie.getValue()).isEqualTo("refresh-value");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSecure()).isEqualTo(secure);
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(cookie.getAttribute("SameSite")).isEqualTo("Lax");
    }

    @Test
    void expirationTargetsTheSameCookie() {
        final var cookie = new RefreshCookie(true).expired();

        assertThat(cookie.getName()).isEqualTo(RefreshCookie.NAME);
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.getMaxAge()).isZero();
        assertThat(cookie.getSecure()).isTrue();
    }
}
