package com.harsh.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${notification.from-email}")
    private String fromEmail;

    @Value("${notification.enabled:false}")
    private boolean emailEnabled;

    public void sendWelcomeEmail(String toEmail, String displayName) {
        if (!emailEnabled) {
            log.info("Email disabled, would send WELCOME to {}", toEmail);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Welcome to Identity Platform");
            message.setText(
                    "Hello " + displayName + ",\n\n" +
                    "Welcome to the Identity Platform! Your account has been successfully created.\n\n" +
                    "You can now log in and start using our services.\n\n" +
                    "Best regards,\n" +
                    "The Identity Platform Team"
            );
            mailSender.send(message);
            log.info("Welcome email sent to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send welcome email to {}: {}", toEmail, e.getMessage(), e);
            throw new RuntimeException("Failed to send welcome email to " + toEmail, e);
        }
    }

    public void sendPasswordChangedAlert(String toEmail) {
        if (!emailEnabled) {
            log.info("Email disabled, would send PASSWORD_CHANGED_ALERT to {}", toEmail);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Security Alert: Password Changed");
            message.setText(
                    "Hello,\n\n" +
                    "This is a security notice. The password for your Identity Platform account was recently changed.\n\n" +
                    "If you made this change, no further action is required.\n\n" +
                    "If you did NOT make this change, please contact our support team immediately and secure your account.\n\n" +
                    "Best regards,\n" +
                    "The Identity Platform Security Team"
            );
            mailSender.send(message);
            log.info("Password changed alert sent to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send password changed alert to {}: {}", toEmail, e.getMessage(), e);
            throw new RuntimeException("Failed to send password changed alert to " + toEmail, e);
        }
    }
}
