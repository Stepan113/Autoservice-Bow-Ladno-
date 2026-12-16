package org.lab.kpoproject.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.lab.kpoproject.validation.PasswordLength;

@Data
public class SignUpRequest {
    @NotBlank(message = "Email не может быть пустым")
    @Email(message = "Email адрес должен быть в формате user@example.com")
    private String email;
    @NotBlank(message = "Пароль не может быть пустым")
    @PasswordLength
    private String password;
    @NotBlank(message = "ФИО не может быть пустым")
    private String fio;
}
