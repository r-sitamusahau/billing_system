package com.utility.billing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main entry point for the WASAC/REG Utility Billing System.
 * Manages postpaid and prepaid water/electricity billing, payments, and notifications.
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class UtilityBillingApplication {

    public static void main(String[] args) {
        SpringApplication.run(UtilityBillingApplication.class, args);
    }
}
