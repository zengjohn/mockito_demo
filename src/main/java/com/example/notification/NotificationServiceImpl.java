package com.example.notification;

import org.springframework.stereotype.Service;

@Service
public class NotificationServiceImpl implements NotificationService {
    @Override
    public void sendWelcomeEmail(String email, String username) {
        System.out.println("发送欢迎邮件给: " + email);
    }

    @Override
    public void sendPaymentConfirmation(String email, String transactionId, double amount) {
        System.out.printf("发送支付确认: %s, 金额: %.2f%n", email, amount);
    }
}
