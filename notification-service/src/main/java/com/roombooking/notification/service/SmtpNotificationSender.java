package com.roombooking.notification.service;

import com.roombooking.notification.config.NotificationProperties;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class SmtpNotificationSender implements NotificationSender {

    private final JavaMailSender mailSender;
    private final NotificationProperties notificationProperties;

    public SmtpNotificationSender(JavaMailSender mailSender, NotificationProperties notificationProperties) {
        this.mailSender = mailSender;
        this.notificationProperties = notificationProperties;
    }

    @Override
    public void send(String recipientEmail, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setTo(recipientEmail);
            helper.setFrom(notificationProperties.mail().fromAddress());
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
        } catch (Exception exception) {
            throw new NotificationSendException("Failed to send email to " + recipientEmail, exception);
        }
    }
}
