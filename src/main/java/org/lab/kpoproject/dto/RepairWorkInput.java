package org.lab.kpoproject.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class RepairWorkInput {

    @NotBlank(message = "Укажите код вида работ")
    private String workCode;

    @NotNull(message = "Передайте список деталей")
    private List<@NotNull @Valid PartQuantityInput> parts;
}
