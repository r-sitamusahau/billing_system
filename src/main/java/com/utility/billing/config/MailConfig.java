package com.utility.billing.config;

import org.springframework.context.annotation.Configuration;

/**
 * Mail configuration — JavaMailSender is auto-configured from spring.mail.* in application.yml.
 * Required settings: host=smtp.gmail.com, port=587, username, app-password.
 */
@Configuration
public class MailConfig {
}
