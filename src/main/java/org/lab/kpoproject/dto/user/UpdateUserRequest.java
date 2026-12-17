package org.lab.kpoproject.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateUserRequest {
    @NotBlank(message = "Email не может быть пустым")
    @Email(message = "Email адрес должен быть в формате user@example.com")
    @Size(max = 255)
    private String email;
    @NotBlank(message = "ФИО не может быть пустым")
    @Size(max = 255)
    private String fio;
}
