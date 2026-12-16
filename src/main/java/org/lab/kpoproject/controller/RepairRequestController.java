package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.RepairRequestInput;
import org.lab.kpoproject.dto.RepairRequestResponse;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.service.RepairRequestService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping(RepairRequestController.PATH)
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class RepairRequestController {

    static final String PATH = Constant.API + "/repair-requests";
    private static final Sort NEWEST_FIRST =
            Sort.by(Sort.Direction.DESC, "createdAt", "id");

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
        if (page < 0 || size < 1 || size > 100 ||
                (long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid pagination");
        }
        final PageRequest pageable = PageRequest.of(page, size, NEWEST_FIRST);
        return new PagedModel<>(service.getPage(user, pageable));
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
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal final User user,
            @PathVariable("id") final String id) {
        service.delete(user, id);
    }
}
