package com.alan.VillagerTradeManager.validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;


public class ValidationResult<T> {

    private final boolean valid;
    private final T value;
    private final List<String> errors;

    
    private ValidationResult(boolean valid, T value, List<String> errors) {
        this.valid = valid;
        this.value = value;
        this.errors = errors != null ? new ArrayList<>(errors) : new ArrayList<>();
    }

    
    public static <T> ValidationResult<T> success(T value) {
        return new ValidationResult<>(true, value, null);
    }

    
    public static <T> ValidationResult<T> failure(String... errors) {
        return new ValidationResult<>(false, null, List.of(errors));
    }

    
    public static <T> ValidationResult<T> failure(List<String> errors) {
        return new ValidationResult<>(false, null, errors);
    }

    
    public boolean isValid() {
        return valid;
    }

    
    public boolean isInvalid() {
        return !valid;
    }

    
    public T getValue() {
        if (!valid) {
            throw new IllegalStateException("Cannot get value from invalid validation result");
        }
        return value;
    }

    
    public Optional<T> getValueOptional() {
        return Optional.ofNullable(value);
    }

    
    public List<String> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    
    public Optional<String> getFirstError() {
        return errors.isEmpty() ? Optional.empty() : Optional.of(errors.get(0));
    }

    
    public <U> ValidationResult<CombinedResult<T, U>> and(ValidationResult<U> other) {
        if (this.valid && other.isValid()) {
            return ValidationResult.success(new CombinedResult<>(this.value, other.getValue()));
        }

        List<String> combinedErrors = new ArrayList<>(this.errors);
        combinedErrors.addAll(other.errors);
        return ValidationResult.failure(combinedErrors);
    }

    
    public ValidationResult<T> or(ValidationResult<T> other) {
        if (this.valid) {
            return this;
        }
        if (other.isValid()) {
            return other;
        }

        List<String> combinedErrors = new ArrayList<>(this.errors);
        combinedErrors.addAll(other.errors);
        return ValidationResult.failure(combinedErrors);
    }

    
    public <U> ValidationResult<U> map(java.util.function.Function<T, U> mapper) {
        if (valid) {
            return ValidationResult.success(mapper.apply(value));
        }
        return ValidationResult.failure(errors);
    }

    
    public <U> ValidationResult<U> flatMap(java.util.function.Function<T, ValidationResult<U>> mapper) {
        if (valid) {
            return mapper.apply(value);
        }
        return ValidationResult.failure(errors);
    }

    
    public ValidationResult<T> ifValid(java.util.function.Consumer<T> consumer) {
        if (valid) {
            consumer.accept(value);
        }
        return this;
    }

    
    public ValidationResult<T> ifInvalid(java.util.function.Consumer<List<String>> consumer) {
        if (!valid) {
            consumer.accept(errors);
        }
        return this;
    }

    
    public String getErrorMessage() {
        if (valid) {
            return "";
        }
        return String.join(" ", errors);
    }

    
    public String getErrorMessage(String separator) {
        if (valid) {
            return "";
        }
        return String.join(separator, errors);
    }

    @Override
    public String toString() {
        if (valid) {
            return "ValidationResult{valid=true, value=" + value + "}";
        } else {
            return "ValidationResult{valid=false, errors=" + errors + "}";
        }
    }

    
    public static class CombinedResult<T, U> {
        private final T first;
        private final U second;

        public CombinedResult(T first, U second) {
            this.first = first;
            this.second = second;
        }

        public T getFirst() {
            return first;
        }

        public U getSecond() {
            return second;
        }
    }
}
