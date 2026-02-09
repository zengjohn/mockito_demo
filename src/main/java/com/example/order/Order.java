package com.example.order;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class Order {
    private Long id;
    private Long userId;
    private String productSku;
    private int quantity;
    private double totalAmount;
    private OrderStatus status;

    public enum OrderStatus {
        CREATED, PAID, SHIPPED, COMPLETED, CANCELLED
    }
}
