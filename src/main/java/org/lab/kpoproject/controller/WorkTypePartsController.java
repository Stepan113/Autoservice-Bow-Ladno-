package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.repair.WorkTypePartsInput;
import org.lab.kpoproject.dto.repair.WorkTypePartsResponse;
import org.lab.kpoproject.service.repair.WorkTypePartsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constant.API + "/admin/work-types/{code}/parts")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class WorkTypePartsController {

    private final WorkTypePartsService service;

    @GetMapping
    public WorkTypePartsResponse get(@PathVariable("code") final String code) {
        return service.get(code);
    }

    @PutMapping
    public WorkTypePartsResponse replace(
            @PathVariable("code") final String code,
            @Valid @RequestBody final WorkTypePartsInput input) {
        return service.replace(code, input);
    }
}
