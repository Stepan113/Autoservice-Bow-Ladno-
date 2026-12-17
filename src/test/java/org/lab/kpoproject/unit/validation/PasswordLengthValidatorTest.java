package org.lab.kpoproject.unit.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.lab.kpoproject.utils.PasswordGenerator;
import org.lab.kpoproject.validation.PasswordLengthValidator;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordLengthValidatorTest {

    private final PasswordLengthValidator validator =
            new PasswordLengthValidator();

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "1234567")
    void rejectsMissingOrShortPassword(final String value) {
        assertThat(validator.isValid(value, null)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"a, 8, true", "a, 72, true", "a, 73, false",
        "я, 36, true", "я, 37, false", "😀, 18, true", "😀, 19, false"})
    void enforcesUtf8ByteLimit(
            final String character, final int copies, final boolean valid) {
        assertThat(validator.isValid(character.repeat(copies), null))
                .isEqualTo(valid);
    }

    @Test
    void generatedPasswordsIncludeAllCharacterClasses() {
        final String password = new PasswordGenerator().generate();

        assertThat(validator.isValid(password, null)).isTrue();
        assertThat(password).matches("(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9])" +
                "(?=.*[!@#$%^&*])[A-Za-z0-9!@#$%^&*]+");
    }
}
