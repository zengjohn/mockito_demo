package com.example.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResult {
    private boolean success;
    private String transactionId;
    private String errorMessage;

    public static PaymentResult success(String transactionId) {
        return PaymentResult.builder()
                .success(true)
                .transactionId(transactionId)
                .build();
    }

    public static PaymentResult fail(String errorMessage) {
        return PaymentResult.builder()
                .success(false)
                .errorMessage(errorMessage)
                .build();
    }
}
