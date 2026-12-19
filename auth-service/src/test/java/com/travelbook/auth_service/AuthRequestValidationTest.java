package com.travelbook.auth_service;

import static org.junit.jupiter.api.Assertions.*;

import com.travelbook.auth_service.dto.RegisterRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

class AuthRequestValidationTest {

    @Test
    void rejectsInvalidRegistrationAndAcceptsValidRegistration() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            RegisterRequest invalid = new RegisterRequest("not-an-email", "short", null, null, null);
            RegisterRequest valid = new RegisterRequest(
                    "traveller@example.com", "strong-pass-123", "Taylor", "Traveller", null);

            assertFalse(validator.validate(invalid).isEmpty());
            assertTrue(validator.validate(valid).isEmpty());
        }
    }
}
