package com.utility.billing.exception;

/**
 * Thrown when a user lacks permission to perform an action.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
