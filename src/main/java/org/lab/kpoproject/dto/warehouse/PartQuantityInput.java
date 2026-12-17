package org.lab.kpoproject.dto.warehouse;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class PartQuantityInput {

    @NotBlank(message = "Укажите ID детали")
    private String partId;

    @NotNull(message = "Укажите количество")
    @Positive(message = "Количество должно быть больше нуля")
    @Digits(integer = 10, fraction = 0,
            message = "Количество должно быть целым")
    @Max(value = Integer.MAX_VALUE, message = "Количество слишком велико")
    private BigDecimal quantity;
}
