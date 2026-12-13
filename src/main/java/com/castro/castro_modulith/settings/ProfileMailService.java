package com.castro.castro_modulith.settings;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ProfileMailService {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String fromAddress;

    public ProfileMailService(ObjectProvider<JavaMailSender> mailSender,
                              @Value("${app.mail.from:}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void sendTestEmail(String email) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            throw new IllegalStateException("Mail is not configured; configure spring.mail.host or provide a JavaMailSender.");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        if (StringUtils.hasText(fromAddress)) {
            message.setFrom(fromAddress);
        }
        message.setTo(email);
        message.setSubject("Test email");
        message.setText("This is a test email from Castro Modulith.");
        try {
            sender.send(message);
        } catch (MailException exception) {
            throw new IllegalStateException("Failed to send test email; check the mail server configuration and connectivity.", exception);
        }
    }
}