package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.UserResponse;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.service.UserProfileService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constant.API + "/users/me")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserProfileService service;

    public UserController(final UserProfileService service) {
        this.service = service;
    }

    @GetMapping
    public UserResponse getProfile(@AuthenticationPrincipal final User user) {
        return service.getProfile(user);
    }
}
