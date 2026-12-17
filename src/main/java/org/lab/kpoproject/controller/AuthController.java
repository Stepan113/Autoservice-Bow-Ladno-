package org.lab.kpoproject.controller;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.dto.auth.LoginTokens;
import org.lab.kpoproject.dto.auth.SignInRequest;
import org.lab.kpoproject.dto.auth.SignUpRequest;
import org.lab.kpoproject.service.user.UserService;
import org.lab.kpoproject.utils.RefreshCookie;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final UserService service;

    private final RefreshCookie refreshCookie;

    @PostMapping("/registration")
    public boolean registration(
            @Validated
            @RequestBody final SignUpRequest request) {
        service.registration(request);
        return true;
    }

    @PostMapping("/login")
    public String login(@Validated
                        @RequestBody final SignInRequest request,
                        final HttpServletResponse response) {
        final LoginTokens tokens = service.login(request);
        response.addCookie(refreshCookie.create(tokens.refreshToken()));
        return tokens.accessToken();
    }

    @PostMapping("/reload")
    public String reload(
            @CookieValue(value = RefreshCookie.NAME, required = false)
            final String refreshToken,
            final HttpServletResponse response) {
        final String accessToken = service.reload(refreshToken);
        response.addCookie(refreshCookie.create(refreshToken));
        return accessToken;
    }
}
