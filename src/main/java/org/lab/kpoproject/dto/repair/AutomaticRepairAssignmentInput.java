package org.lab.kpoproject.dto.repair;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class AutomaticRepairAssignmentInput {

    @NotNull(message = "Передайте список кодов работ")
    private List<@NotBlank String> workCodes;
}
