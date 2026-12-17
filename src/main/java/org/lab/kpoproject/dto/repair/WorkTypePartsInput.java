package org.lab.kpoproject.dto.repair;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.lab.kpoproject.dto.warehouse.PartQuantityInput;

import java.util.List;

@Getter
@Setter
public class WorkTypePartsInput {

    @NotNull(message = "Передайте список деталей")
    private List<@NotNull @Valid PartQuantityInput> parts;
}
