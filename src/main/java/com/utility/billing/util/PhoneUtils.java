package com.utility.billing.util;

/**
 * Utility for formatting phone numbers with country code.
 */
public final class PhoneUtils {

    private PhoneUtils() {
    }

    public static String resolveCountryCode(String countryCode) {
        return countryCode == null || countryCode.isBlank()
                ? ValidationConstants.DEFAULT_COUNTRY_CODE
                : countryCode;
    }

    public static String formatFullPhone(String countryCode, String phoneNumber) {
        return resolveCountryCode(countryCode) + phoneNumber;
    }
}
