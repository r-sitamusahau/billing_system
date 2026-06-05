package com.utility.billing.service;

import java.math.BigDecimal;

/**
 * Service interface for sending transactional email notifications.
 */
public interface EmailService {

    void sendWelcomeEmail(String to, String customerName);

    void sendAccountCredentialsEmail(String to, String fullName, String email, String plainPassword, String role);

    void sendBillGeneratedEmail(String to, String customerName, String monthYear, BigDecimal amount);

    void sendPaymentReceivedEmail(String to, String customerName, BigDecimal amount, String billNumber, BigDecimal balance);

    void sendOverdueReminderEmail(String to, String customerName, String billNumber, BigDecimal outstandingBalance);
}
