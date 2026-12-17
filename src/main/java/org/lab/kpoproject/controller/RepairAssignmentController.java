package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.repair.AutomaticRepairAssignmentInput;
import org.lab.kpoproject.dto.repair.RepairAssignmentInput;
import org.lab.kpoproject.dto.repair.RepairAssignmentResponse;
import org.lab.kpoproject.dto.repair.WorkTypeResponse;
import org.lab.kpoproject.service.repair.RepairAssignmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(Constant.API + "/admin")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class RepairAssignmentController {

    private static final String ASSIGNMENTS =
            "/repair-requests/{id}/assignments";

    private final RepairAssignmentService service;

    @GetMapping("/work-types")
    public List<WorkTypeResponse> listWorkTypes() {
        return service.listWorkTypes();
    }

    @GetMapping(ASSIGNMENTS)
    public RepairAssignmentResponse getAssignments(
            @PathVariable("id") final String id) {
        return service.getAssignments(id);
    }

    @PutMapping(ASSIGNMENTS)
    public RepairAssignmentResponse replace(
            @PathVariable("id") final String id,
            @Valid @RequestBody final RepairAssignmentInput input) {
        return service.replace(id, input);
    }

    @PutMapping(ASSIGNMENTS + "/automatic")
    public RepairAssignmentResponse replaceAutomatically(
            @PathVariable("id") final String id,
            @Valid @RequestBody final AutomaticRepairAssignmentInput input) {
        return service.replaceAutomatically(id, input.getWorkCodes());
    }
}
