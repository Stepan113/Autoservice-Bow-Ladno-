package org.lab.kpoproject.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

public class PasswordLengthValidator
        implements ConstraintValidator<PasswordLength, String> {

    @Override
    public boolean isValid(
            final String password,
            final ConstraintValidatorContext context) {
        return password != null && password.length() >= 8 &&
                password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
