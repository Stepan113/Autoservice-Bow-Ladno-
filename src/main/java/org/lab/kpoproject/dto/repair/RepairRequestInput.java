package org.lab.kpoproject.dto.repair;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RepairRequestInput {

    @NotBlank(message = "Укажите автомобиль")
    @Size(max = 120, message = "Автомобиль: не больше 120 символов")
    private String vehicle;

    @NotBlank(message = "Опишите причину обращения")
    @Size(max = 2000, message = "Описание: не больше 2000 символов")
    private String description;
}
