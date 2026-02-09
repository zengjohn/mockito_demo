package com.example.order;

import com.example.payment.PaymentResult;
import com.example.payment.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class OrderService {

    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final OrderRepository orderRepository;

    /**
     * 创建订单: 检查库存 -> 扣减库存 -> 支付 -> 保存订单
     * 关键: 支付失败时要回滚库存(补偿事务)
     */
    public Order createOrder(Long userId, String productSku, int quantity, double amount) {
        log.info("创建订单: userId={}, sku={}, qty={}", userId, productSku, quantity);

        // 1. 检查库存
        if (!inventoryService.checkStock(productSku, quantity)) {
            throw new InsufficientStockException("库存不足: " + productSku);
        }

        // 2. 预占库存
        boolean reserved = inventoryService.reserve(productSku, quantity);
        if (!reserved) {
            throw new StockReserveException("库存预留失败");
        }

        Order order = null;
        try {
            // 3. 支付
            PaymentResult payment = paymentService.charge(userId, amount);

            if (!payment.isSuccess()) {
                throw new PaymentException("支付失败: " + payment.getErrorMessage());
            }

            // 4. 创建订单
            order = Order.builder()
                    .userId(userId)
                    .productSku(productSku)
                    .quantity(quantity)
                    .totalAmount(amount)
                    .status(Order.OrderStatus.PAID)
                    .build();
            Order savedOrder = orderRepository.save(order);
            log.info("订单创建成功: orderId={}", savedOrder.getId());

            return savedOrder;
        } catch (Exception e) {
            // 5. 补偿: 释放库存
            log.error("订单创建失败, 回滚库存", e);
            inventoryService.release(productSku, quantity);
            throw e;
        }
    }

    // 自定义异常
    public static class InsufficientStockException extends RuntimeException {
        public InsufficientStockException(String message) { super(message); }
    }

    public static class StockReserveException extends RuntimeException {
        public StockReserveException(String message) { super(message); }
    }

    public static class PaymentException extends RuntimeException {
        public PaymentException(String message) { super(message); }
    }


}
