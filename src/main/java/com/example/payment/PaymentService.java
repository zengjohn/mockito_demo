package com.example.payment;

public interface PaymentService {
    PaymentResult charge(Long userId, double amount);
    PaymentResult refund(String transactionId);
}
