package com.utility.billing.exception;

/**
 * Thrown when a business rule constraint is violated.
 */
public class BusinessRuleViolationException extends RuntimeException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
