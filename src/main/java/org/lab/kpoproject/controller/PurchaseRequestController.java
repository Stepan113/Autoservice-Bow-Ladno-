package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.warehouse.PurchaseRequestInput;
import org.lab.kpoproject.dto.warehouse.PurchaseRequestResponse;
import org.lab.kpoproject.service.warehouse.PurchaseRequestService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping(PurchaseRequestController.PATH)
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class PurchaseRequestController {

    static final String PATH = Constant.API + "/admin/purchase-requests";

    private final PurchaseRequestService service;

    @PostMapping
    public ResponseEntity<PurchaseRequestResponse> create(
            @Valid @RequestBody final PurchaseRequestInput input) {
        final PurchaseRequestResponse request = service.create(input);
        final URI location = URI.create(PATH + "/" + request.getId());
        return ResponseEntity.created(location).body(request);
    }

    @GetMapping("/{id}")
    public PurchaseRequestResponse getById(
            @PathVariable("id") final String id) {
        return service.getById(id);
    }
}
