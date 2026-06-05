package com.utility.billing.util;

/**
 * Application-wide constants to avoid magic numbers in business logic.
 */
public final class AppConstants {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final String DEFAULT_SORT_BY = "createdAt";
    public static final String SORT_ASC = "asc";
    public static final String SORT_DESC = "desc";
    public static final String BILL_NUMBER_PREFIX = "BILL-";
    public static final String PAYMENT_REFERENCE_PREFIX = "PAY-";

    private AppConstants() {
    }
}
