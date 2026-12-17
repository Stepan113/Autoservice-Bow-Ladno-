package org.lab.kpoproject.dto.report;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrdersReportEmailInput(
        @NotBlank @Email @Size(max = 254) String email) {
}
