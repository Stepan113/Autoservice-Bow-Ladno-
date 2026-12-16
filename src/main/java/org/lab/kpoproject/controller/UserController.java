package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.UpdateUserRequest;
import org.lab.kpoproject.dto.UserResponse;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.service.UserProfileService;
import org.lab.kpoproject.utils.RefreshCookie;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constant.API + "/users/me")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class UserController {

    private final UserProfileService service;
    private final RefreshCookie refreshCookie;

    @GetMapping
    public UserResponse getProfile(@AuthenticationPrincipal final User user) {
        return service.getProfile(user);
    }

    @PutMapping
    public UserResponse updateProfile(
            @AuthenticationPrincipal final User user,
            @Validated @RequestBody final UpdateUserRequest request,
            final HttpServletResponse response) {
        final String oldEmail = user.getEmail();
        final UserResponse profile = service.updateProfile(user, request);
        if (!oldEmail.equals(profile.getEmail())) {
            response.addCookie(refreshCookie.expired());
            response.setHeader("X-Reauthentication-Required", "true");
        }
        return profile;
    }
}
