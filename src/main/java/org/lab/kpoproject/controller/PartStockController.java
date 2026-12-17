package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.warehouse.PartStockResponse;
import org.lab.kpoproject.service.warehouse.PartStockService;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constant.API + "/admin/parts")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class PartStockController {

    private final PartStockService service;

    @GetMapping
    public PagedModel<PartStockResponse> list(
            @RequestParam(name = "page", defaultValue = "0") final int page,
            @RequestParam(name = "size", defaultValue = "20") final int size) {
        return new PagedModel<>(service.getPage(page, size));
    }

    @GetMapping("/{id}")
    public PartStockResponse getById(@PathVariable("id") final String id) {
        return service.getById(id);
    }
}
