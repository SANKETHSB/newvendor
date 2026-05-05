package com.infosys.vms.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Validates password complexity based on configurable rules.
 */
@Component
public class PasswordValidator implements ConstraintValidator<ValidPassword, String> {

    @Value("${app.security.password.min-length:8}")
    private int minLength;

    @Value("${app.security.password.require-uppercase:true}")
    private boolean requireUppercase;

    @Value("${app.security.password.require-lowercase:true}")
    private boolean requireLowercase;

    @Value("${app.security.password.require-digit:true}")
    private boolean requireDigit;

    @Value("${app.security.password.require-special:true}")
    private boolean requireSpecial;

    @Override
    public void initialize(ValidPassword constraintAnnotation) {
        // No initialization needed
    }

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null || password.isBlank()) {
            return false;
        }

        StringBuilder errorMessage = new StringBuilder("Password must ");
        boolean isValid = true;

        // Check minimum length
        if (password.length() < minLength) {
            errorMessage.append("be at least ").append(minLength).append(" characters");
            isValid = false;
        }

        // Check uppercase
        if (requireUppercase && !password.matches(".*[A-Z].*")) {
            if (!isValid) errorMessage.append(", ");
            errorMessage.append("contain at least one uppercase letter");
            isValid = false;
        }

        // Check lowercase
        if (requireLowercase && !password.matches(".*[a-z].*")) {
            if (!isValid) errorMessage.append(", ");
            errorMessage.append("contain at least one lowercase letter");
            isValid = false;
        }

        // Check digit
        if (requireDigit && !password.matches(".*\\d.*")) {
            if (!isValid) errorMessage.append(", ");
            errorMessage.append("contain at least one digit");
            isValid = false;
        }

        // Check special character
        if (requireSpecial && !password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) {
            if (!isValid) errorMessage.append(", ");
            errorMessage.append("contain at least one special character");
            isValid = false;
        }

        if (!isValid) {
            errorMessage.append(".");
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(errorMessage.toString())
                    .addConstraintViolation();
        }

        return isValid;
    }
}
