package com.utility.billing.util;

/**
 * Shared validation patterns and defaults for DTO validation annotations.
 */
public final class ValidationConstants {

    public static final String DEFAULT_COUNTRY_CODE = "+250";

    public static final String PASSWORD_PATTERN =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#])[A-Za-z\\d@$!%*?&#]{8,}$";

    public static final String PASSWORD_MESSAGE =
            "Password must be at least 8 characters and include uppercase, lowercase, digit, and special character (@$!%*?&#)";

    public static final String PHONE_PATTERN = "^[0-9]{9,12}$";

    public static final String PHONE_MESSAGE = "Phone number must contain 9-12 digits without country code";

    public static final String COUNTRY_CODE_PATTERN = "^\\+[0-9]{1,4}$";

    private ValidationConstants() {
    }
}
