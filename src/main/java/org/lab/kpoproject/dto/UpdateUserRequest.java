package org.lab.kpoproject.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateUserRequest {
    @NotBlank(message = "Email не может быть пустым")
    @Email(message = "Email адрес должен быть в формате user@example.com")
    private String email;
    @NotBlank(message = "ФИО не может быть пустым")
    private String fio;
}
