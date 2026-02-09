package com.example.notification;

public interface NotificationService {
    void sendWelcomeEmail(String email, String username);
    void sendPaymentConfirmation(String email, String transactionId, double amount);
}
