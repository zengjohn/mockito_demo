package com.example.payment;

import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    public PaymentResult charge(Long userId, double amount) {
        return PaymentResult.success("REAL-TXN-" + System.currentTimeMillis());
    }

    public PaymentResult refund(String transactionId) {
        return PaymentResult.success("REFUND-" + transactionId);
    }

}
