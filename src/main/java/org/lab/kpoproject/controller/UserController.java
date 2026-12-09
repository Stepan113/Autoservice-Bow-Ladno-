package org.lab.kpoproject.controller;

import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.UpdateUserRequest;
import org.lab.kpoproject.dto.UserResponse;
import org.lab.kpoproject.dto.auth.SignUpRequest;
import org.lab.kpoproject.service.UserManagementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(Constant.API + "/admin/users")
public class UserController {

    private final UserManagementService service;

    public UserController(final UserManagementService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(
            @Validated @RequestBody final SignUpRequest request) {
        final UserResponse user = service.create(request);
        final URI location = URI.create(
                Constant.API + "/admin/users/" + user.getId());
        return ResponseEntity.created(location).body(user);
    }

    @GetMapping
    public List<UserResponse> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public UserResponse getById(@PathVariable final String id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public UserResponse update(
            @PathVariable final String id,
            @Validated @RequestBody final UpdateUserRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable final String id) {
        service.delete(id);
    }
}
