package com.utility.billing.service.impl;

import com.utility.billing.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import java.math.BigDecimal;

/**
 * Email service implementation using Spring Mail with HTML templates.
 * Sends all transactional emails: registration, welcome, bill, payment, overdue.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Override
    @Async("emailTaskExecutor")
    public void sendAccountCredentialsEmail(String to, String fullName, String email,
                                             String plainPassword, String role) {
        log.info("Sending account credentials email to {}", to);
        String subject = "Your Utility Billing System Account";
        String body = buildHtml("Account Created", "Dear " + fullName + ",<br><br>" +
                "Your account has been created by the administrator.<br><br>" +
                "<table style='font-family:monospace;line-height:1.8;'>" +
                "<tr><td>Email:</td><td><strong>" + email + "</strong></td></tr>" +
                "<tr><td>Password:</td><td><strong>" + plainPassword + "</strong></td></tr>" +
                "<tr><td>Role:</td><td><strong>" + role + "</strong></td></tr>" +
                "</table><br>" +
                "Please keep your credentials safe.<br><br>" +
                "- WASAC Billing System");
        sendEmail(to, subject, body);
    }

    @Override
    @Async("emailTaskExecutor")
    public void sendWelcomeEmail(String to, String customerName) {
        log.info("Sending welcome email to {}", to);
        String subject = "Welcome to WASAC/REG Utility Billing";
        String body = buildHtml("Welcome", "Dear " + customerName + ",<br><br>" +
                "Welcome to the WASAC/REG Utility Billing System!<br><br>" +
                "Your customer account has been created successfully. " +
                "You can log in with your email and password to view your bills, " +
                "payment history, and notifications through our portal.<br><br>" +
                "Thank you for choosing WASAC/REG.");
        sendEmail(to, subject, body);
    }

    @Override
    @Async("emailTaskExecutor")
    public void sendBillGeneratedEmail(String to, String customerName, String monthYear, BigDecimal amount) {
        log.info("Sending bill generated email to {}", to);
        String subject = "Utility Bill Generated - " + monthYear;
        String body = buildHtml("Bill Generated",
                "Dear " + customerName + ",<br><br>Your " + monthYear +
                " utility bill of <strong>" + amount + " FRW</strong> has been successfully processed.");
        sendEmail(to, subject, body);
    }

    @Override
    @Async("emailTaskExecutor")
    public void sendPaymentReceivedEmail(String to, String customerName, BigDecimal amount,
                                         String billNumber, BigDecimal balance) {
        log.info("Sending payment received email to {}", to);
        String subject = "Payment Received - " + billNumber;
        String body = buildHtml("Payment Received", "Dear " + customerName + ",<br><br>" +
                "Your payment of <strong>" + amount + " FRW</strong> for bill <strong>" + billNumber +
                "</strong> has been received. Outstanding balance: <strong>" + balance + " FRW</strong>.");
        sendEmail(to, subject, body);
    }

    @Override
    @Async("emailTaskExecutor")
    public void sendOverdueReminderEmail(String to, String customerName, String billNumber,
                                         BigDecimal outstandingBalance) {
        log.info("Sending overdue reminder email to {}", to);
        String subject = "Overdue Bill Reminder - " + billNumber;
        String body = buildHtml("Overdue Reminder", "Dear " + customerName + ",<br><br>" +
                "Your utility bill <strong>" + billNumber + "</strong> with outstanding balance of " +
                "<strong>" + outstandingBalance + " FRW</strong> is overdue. Please pay immediately.");
        sendEmail(to, subject, body);
    }

    private String buildHtml(String title, String content) {
        return "<html><body style='font-family:Arial,sans-serif;padding:20px;'>" +
                "<h2 style='color:#0066cc;'>" + title + "</h2>" +
                "<p>" + content + "</p>" +
                "<hr><p style='color:#888;font-size:12px;'>WASAC/REG Utility Billing System</p>" +
                "</body></html>";
    }

    private void sendEmail(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail, "WASAC/REG Utility Billing");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Email sent successfully to {} | subject: {}", to, subject);
        } catch (Exception e) {
            log.error("FAILED to send email to {} | subject: {} | error: {}", to, subject, e.getMessage(), e);
        }
    }
}
