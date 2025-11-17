package com.alan.VillagerTradeManager.validation;

import org.junit.Test;
import static org.junit.Assert.*;


public class InputValidatorTest {

    
    

    @Test
    public void testValidateEmeraldCost_Valid() {
        ValidationResult<Integer> result = InputValidator.validateEmeraldCost("30");
        assertTrue(result.isValid());
        assertEquals(Integer.valueOf(30), result.getValue());
    }

    @Test
    public void testValidateEmeraldCost_Invalid() {
        ValidationResult<Integer> result = InputValidator.validateEmeraldCost("0");
        assertFalse(result.isValid());
        assertTrue(result.getFirstError().isPresent());
        assertFalse(result.getFirstError().get().isEmpty());
    }

    @Test
    public void testValidateEmeraldCost_TooHigh() {
        ValidationResult<Integer> result = InputValidator.validateEmeraldCost("100");
        assertFalse(result.isValid());
        assertTrue(result.getFirstError().get().contains("cannot exceed"));
    }

    @Test
    public void testValidatePositiveInteger_Valid() {
        ValidationResult<Integer> result = InputValidator.validatePositiveInteger("42", "test value");
        assertTrue(result.isValid());
        assertEquals(Integer.valueOf(42), result.getValue());
    }

    @Test
    public void testValidatePositiveInteger_Invalid() {
        ValidationResult<Integer> result = InputValidator.validatePositiveInteger("not_a_number", "test value");
        assertFalse(result.isValid());
        assertTrue(result.getFirstError().get().contains("Invalid test value"));
    }

    @Test
    public void testValidateBoolean_Valid() {
        ValidationResult<Boolean> result = InputValidator.validateBoolean("on", "test setting");
        assertTrue(result.isValid());
        assertTrue(result.getValue());

        result = InputValidator.validateBoolean("off", "test setting");
        assertTrue(result.isValid());
        assertFalse(result.getValue());
    }

    @Test
    public void testValidateBoolean_Invalid() {
        ValidationResult<Boolean> result = InputValidator.validateBoolean("maybe", "test setting");
        assertFalse(result.isValid());
        assertTrue(result.getFirstError().get().contains("Invalid test setting"));
    }

    @Test
    public void testValidationResult_Combine() {
        ValidationResult<String> valid = ValidationResult.success("test");
        ValidationResult<String> invalid = ValidationResult.failure("error");

        ValidationResult<ValidationResult.CombinedResult<String, String>> combined = valid.and(invalid);
        assertFalse(combined.isValid());

        ValidationResult<String> orResult = valid.or(invalid);
        assertTrue(orResult.isValid());
        assertEquals("test", orResult.getValue());
    }
}
