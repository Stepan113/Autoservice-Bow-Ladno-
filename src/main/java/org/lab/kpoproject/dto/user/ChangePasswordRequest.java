package org.lab.kpoproject.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.lab.kpoproject.validation.PasswordLength;

@Getter
@Setter
public class ChangePasswordRequest {

    @NotBlank(message = "Укажите текущий пароль")
    private String currentPassword;

    @NotBlank(message = "Укажите новый пароль")
    @PasswordLength
    private String newPassword;
}
