package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.user.NewAdminRequest;
import org.lab.kpoproject.service.user.AdminService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constant.API + "/admin")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final AdminService service;

    public AdminController(final AdminService service) {
        this.service = service;
    }

    @PostMapping
    public boolean createNewAdmin(
            @RequestBody
            @Validated final NewAdminRequest request) {
        service.createNewAdmin(request);
        return true;
    }
}
