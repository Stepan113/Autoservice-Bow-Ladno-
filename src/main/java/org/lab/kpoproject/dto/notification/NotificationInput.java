package org.lab.kpoproject.dto.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class NotificationInput {

    @NotEmpty(message = "Выберите получателей")
    @Size(max = 100, message = "Максимум 100 получателей")
    private List<@NotBlank String> userIds;

    @NotBlank(message = "Введите тему письма")
    @Size(max = 160, message = "Тема должна быть не длиннее 160 символов")
    @Pattern(regexp = "[^\\r\\n]*", message = "Тема должна быть в одну строку")
    private String subject;

    @NotBlank(message = "Введите текст письма")
    @Size(max = 5000, message = "Текст должен быть не длиннее 5000 символов")
    private String body;
}
