package org.lab.kpoproject.dto.repair;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class RepairAssignmentInput {

    @NotNull(message = "Передайте список работ")
    private List<@NotNull @Valid RepairWorkInput> works;
}
