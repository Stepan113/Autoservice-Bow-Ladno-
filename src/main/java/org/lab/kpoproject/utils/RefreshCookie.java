package org.lab.kpoproject.utils;

import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RefreshCookie {

    public static final String NAME = "refresh_token";

    private final boolean secure;

    public RefreshCookie(
            @Value("${auth.cookie-secure:false}") final boolean secure) {
        this.secure = secure;
    }

    public Cookie create(final String token) {
        final Cookie cookie = new Cookie(NAME, token);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setPath("/");
        cookie.setAttribute("SameSite", "Lax");
        return cookie;
    }

    public Cookie expired() {
        final Cookie cookie = create("");
        cookie.setMaxAge(0);
        return cookie;
    }
}
