package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.repair.RepairRequestInput;
import org.lab.kpoproject.dto.repair.RepairRequestResponse;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.service.repair.RepairRequestService;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping(RepairRequestController.PATH)
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class RepairRequestController {

    static final String PATH = Constant.API + "/repair-requests";

    private final RepairRequestService service;

    @PostMapping
    public ResponseEntity<RepairRequestResponse> create(
            @AuthenticationPrincipal final User user,
            @Valid @RequestBody final RepairRequestInput input) {
        final RepairRequestResponse result = service.create(user, input);
        final URI location = URI.create(PATH + "/" + result.getId());
        return ResponseEntity.created(location).body(result);
    }

    @GetMapping
    public PagedModel<RepairRequestResponse> list(
            @AuthenticationPrincipal final User user,
            @RequestParam(name = "page", defaultValue = "0") final int page,
            @RequestParam(name = "size", defaultValue = "20") final int size) {
        return new PagedModel<>(service.getPage(user, page, size));
    }

    @GetMapping("/{id}")
    public RepairRequestResponse getById(
            @AuthenticationPrincipal final User user,
            @PathVariable("id") final String id) {
        return service.getById(user, id);
    }

    @PutMapping("/{id}")
    public RepairRequestResponse update(
            @AuthenticationPrincipal final User user,
            @PathVariable("id") final String id,
            @Valid @RequestBody final RepairRequestInput input) {
        return service.update(user, id, input);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal final User user,
            @PathVariable("id") final String id) {
        service.delete(user, id);
        return ResponseEntity.noContent().build();
    }
}
