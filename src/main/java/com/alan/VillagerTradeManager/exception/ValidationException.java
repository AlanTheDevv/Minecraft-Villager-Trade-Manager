package com.alan.VillagerTradeManager.exception;


public class ValidationException extends VillagerTradeException {

    private final String fieldName;
    private final Object invalidValue;

    public ValidationException(String message) {
        super(message, "Validation", null, true);
        this.fieldName = null;
        this.invalidValue = null;
    }

    public ValidationException(String message, Throwable cause) {
        super(message, "Validation", null, true, cause);
        this.fieldName = null;
        this.invalidValue = null;
    }

    public ValidationException(String message, String fieldName) {
        super(message, "Validation", "validate", true);
        this.fieldName = fieldName;
        this.invalidValue = null;
    }

    public ValidationException(String message, String fieldName, Object invalidValue) {
        super(message, "Validation", "validate", true);
        this.fieldName = fieldName;
        this.invalidValue = invalidValue;
    }

    public ValidationException(String message, String fieldName, Object invalidValue, Throwable cause) {
        super(message, "Validation", "validate", true, cause);
        this.fieldName = fieldName;
        this.invalidValue = invalidValue;
    }

    public String getFieldName() {
        return fieldName;
    }

    public Object getInvalidValue() {
        return invalidValue;
    }

    @Override
    public String getMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append(super.getMessage());
        if (fieldName != null) {
            sb.append(" [Field: ").append(fieldName).append("]");
        }
        if (invalidValue != null) {
            sb.append(" [Invalid Value: ").append(invalidValue).append("]");
        }
        return sb.toString();
    }
}
