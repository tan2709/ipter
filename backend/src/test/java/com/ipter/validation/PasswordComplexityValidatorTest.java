package com.ipter.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for PasswordComplexityValidator
 */
public class PasswordComplexityValidatorTest {

    private Validator validator;

    @BeforeEach
    public void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    /**
     * Test DTO for validation
     */
    static class TestPasswordDTO {
        @PasswordComplexity
        private String password;

        public TestPasswordDTO(String password) {
            this.password = password;
        }

        public String getPassword() {
            return password;
        }
    }

    @Test
    public void testValidPassword() {
        // Valid password with all requirements
        TestPasswordDTO dto = new TestPasswordDTO("ValidPass123!");
        Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
        assertTrue(violations.isEmpty(), "Valid password should not have violations");
    }

    @Test
    public void testPasswordTooShort() {
        // Password less than 12 characters
        TestPasswordDTO dto = new TestPasswordDTO("Short1!");
        Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
        assertFalse(violations.isEmpty(), "Password less than 12 characters should fail");
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("12 characters")),
            "Error message should mention 12 characters");
    }

    @Test
    public void testPasswordNoUppercase() {
        // Password without uppercase letter
        TestPasswordDTO dto = new TestPasswordDTO("validpass123!");
        Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
        assertFalse(violations.isEmpty(), "Password without uppercase should fail");
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("uppercase")),
            "Error message should mention uppercase");
    }

    @Test
    public void testPasswordNoLowercase() {
        // Password without lowercase letter
        TestPasswordDTO dto = new TestPasswordDTO("VALIDPASS123!");
        Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
        assertFalse(violations.isEmpty(), "Password without lowercase should fail");
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("lowercase")),
            "Error message should mention lowercase");
    }

    @Test
    public void testPasswordNoDigit() {
        // Password without digit
        TestPasswordDTO dto = new TestPasswordDTO("ValidPassword!");
        Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
        assertFalse(violations.isEmpty(), "Password without digit should fail");
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("digit")),
            "Error message should mention digit");
    }

    @Test
    public void testPasswordNoSpecialCharacter() {
        // Password without special character
        TestPasswordDTO dto = new TestPasswordDTO("ValidPass123");
        Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
        assertFalse(violations.isEmpty(), "Password without special character should fail");
        assertTrue(violations.stream()
            .anyMatch(v -> v.getMessage().contains("special character")),
            "Error message should mention special character");
    }

    @Test
    public void testPasswordNull() {
        // Null password
        TestPasswordDTO dto = new TestPasswordDTO(null);
        Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
        assertFalse(violations.isEmpty(), "Null password should fail");
    }

    @Test
    public void testPasswordWithAllSpecialCharacters() {
        // Test various special characters
        String[] validPasswords = {
            "ValidPass123!",
            "ValidPass123@",
            "ValidPass123#",
            "ValidPass123$",
            "ValidPass123%",
            "ValidPass123^",
            "ValidPass123&",
            "ValidPass123*",
            "ValidPass123(",
            "ValidPass123)",
            "ValidPass123_",
            "ValidPass123+",
            "ValidPass123-",
            "ValidPass123=",
            "ValidPass123[",
            "ValidPass123]",
            "ValidPass123{",
            "ValidPass123}",
            "ValidPass123;",
            "ValidPass123:",
            "ValidPass123'",
            "ValidPass123\"",
            "ValidPass123\\",
            "ValidPass123|",
            "ValidPass123,",
            "ValidPass123.",
            "ValidPass123<",
            "ValidPass123>",
            "ValidPass123/",
            "ValidPass123?"
        };

        for (String password : validPasswords) {
            TestPasswordDTO dto = new TestPasswordDTO(password);
            Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
            assertTrue(violations.isEmpty(), 
                "Password with special character '" + password.charAt(password.length() - 1) + "' should be valid");
        }
    }

    @Test
    public void testPasswordExactly12Characters() {
        // Password with exactly 12 characters
        TestPasswordDTO dto = new TestPasswordDTO("ValidPass1!");
        Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
        assertTrue(violations.isEmpty(), "Password with exactly 12 characters should be valid");
    }

    @Test
    public void testPasswordLongerThan12Characters() {
        // Password longer than 12 characters
        TestPasswordDTO dto = new TestPasswordDTO("ValidPassword123!@#");
        Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
        assertTrue(violations.isEmpty(), "Password longer than 12 characters should be valid");
    }

    @Test
    public void testPasswordWithMultipleViolations() {
        // Password with multiple violations (too short, no uppercase, no special char)
        TestPasswordDTO dto = new TestPasswordDTO("short123");
        Set<ConstraintViolation<TestPasswordDTO>> violations = validator.validate(dto);
        assertFalse(violations.isEmpty(), "Password with multiple violations should fail");
        // Should fail on the first check (length)
        assertEquals(1, violations.size(), "Should return first violation encountered");
    }
}

