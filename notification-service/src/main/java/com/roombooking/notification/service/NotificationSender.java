package com.roombooking.notification.service;

public interface NotificationSender {

    void send(String recipientEmail, String subject, String htmlBody);
}
