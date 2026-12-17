package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.repair.AdminRepairRequestInput;
import org.lab.kpoproject.dto.repair.AdminRepairRequestResponse;
import org.lab.kpoproject.entity.RepairRequestStatus;
import org.lab.kpoproject.service.repair.AdminRepairRequestService;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constant.API + "/admin/repair-requests")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class AdminRepairRequestController {

    private final AdminRepairRequestService service;

    @GetMapping
    public PagedModel<AdminRepairRequestResponse> list(
            @RequestParam(name = "status", required = false)
            final RepairRequestStatus status,
            @RequestParam(name = "ownerId", required = false)
            final String ownerId,
            @RequestParam(name = "page", defaultValue = "0") final int page,
            @RequestParam(name = "size", defaultValue = "20") final int size) {
        return new PagedModel<>(service.getPage(status, ownerId, page, size));
    }

    @GetMapping("/{id}")
    public AdminRepairRequestResponse getById(
            @PathVariable("id") final String id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public AdminRepairRequestResponse update(
            @PathVariable("id") final String id,
            @Valid @RequestBody final AdminRepairRequestInput input) {
        return service.update(id, input);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") final String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
