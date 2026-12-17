package org.lab.kpoproject.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class PurchaseRequestInput {

    @NotEmpty(message = "Добавьте хотя бы одну деталь")
    private List<@NotNull @Valid PurchaseRequestItemInput> items;
}
