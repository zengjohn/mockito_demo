package com.example.order;

import com.example.payment.PaymentResult;
import com.example.payment.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 复杂业务场景测试：库存、支付、补偿事务
 */
@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {
    @Mock
    private InventoryService inventoryService;

    @Mock
    private PaymentService paymentService;

    @Mock
    private OrderRepository orderRepository;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(inventoryService, paymentService, orderRepository);
    }

    @Test
    @DisplayName("创建订单成功：完整流程验证")
    void shouldCreateOrderSuccessfully() {
        // Given
        Long userId = 1L;
        String sku = "IPHONE-15";
        int qty = 2;
        double amount = 19999.0;

        // 配置 Mock 链
        when(inventoryService.checkStock(sku, qty)).thenReturn(true);
        when(inventoryService.reserve(sku, qty)).thenReturn(true);
        when(paymentService.charge(userId, amount))
                .thenReturn(PaymentResult.success("TXN-ORDER-001"));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order order = inv.getArgument(0);
            order.setId(100L);
            return order;
        });

        // When
        Order order = orderService.createOrder(userId, sku, qty, amount);

        // Then
        assertThat(order.getId()).isEqualTo(100L);
        assertThat(order.getStatus()).isEqualTo(Order.OrderStatus.PAID);

        // 验证调用顺序（关键！）
        InOrder inOrder = inOrder(inventoryService, paymentService, orderRepository);
        inOrder.verify(inventoryService).checkStock(sku, qty);
        inOrder.verify(inventoryService).reserve(sku, qty);
        inOrder.verify(paymentService).charge(userId, amount);
        inOrder.verify(orderRepository).save(order);

        // 确保没有回滚
        verify(inventoryService, never()).release(anyString(), anyInt());
    }

    @Test
    @DisplayName("创建订单失败：库存不足，不调用后续服务")
    void shouldFail_WhenInsufficientStock() {
        when(inventoryService.checkStock("SKU-001", 10)).thenReturn(false);

        assertThatThrownBy(() -> orderService.createOrder(1L, "SKU-001", 10, 1000.00))
                .isInstanceOf(OrderService.InsufficientStockException.class)
                .hasMessageContaining("库存不足");

        // 验证：库存检查后就没有后续操作
        verify(inventoryService).checkStock("SKU-001", 10);
        verify(inventoryService, never()).reserve(anyString(), anyInt());
        verify(paymentService, never()).charge(anyLong(), anyInt());
    }

    @Test
    @DisplayName("创建订单失败：支付异常，触发库存回滚（补偿事务）")
    void shouldRollbackStock_WhenPaymentFails() {
        // Given
        String sku = "MACBOOK-PRO";
        int qty = 1;

        when(inventoryService.checkStock(sku, qty)).thenReturn(true);
        when(inventoryService.reserve(sku, qty)).thenReturn(true);
        when(paymentService.charge(anyLong(), anyDouble()))
                .thenReturn(PaymentResult.fail("余额不足"));

        // When & Then
        assertThatThrownBy(() -> orderService.createOrder(1L, sku, qty, 29999.0))
                .isInstanceOf(OrderService.PaymentException.class)
                .hasMessageContaining("支付失败");

        // 关键验证：支付失败后必须回滚库存
        verify(inventoryService).release(sku, qty);
    }

    @Test
    @DisplayName("创建订单失败：支付抛出异常，同样触发回滚")
    void shouldRollbackStock_WhenPaymentThrowsException() {
        when(inventoryService.checkStock(anyString(), anyInt())).thenReturn(true);
        when(inventoryService.reserve(anyString(), anyInt())).thenReturn(true);
        when(paymentService.charge(anyLong(), anyDouble()))
                .thenThrow(new RuntimeException("网络超时"));

        assertThatThrownBy(() -> orderService.createOrder(1L, "SKU", 1, 100.00))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("网络超时");

        // 即使抛出异常，也要回滚
        verify(inventoryService).release(anyString(), anyInt());
    }

    @Test
    @DisplayName("创建订单失败：库存预留失败")
    void shouldFail_WhenReserveStockFails() {
        when(inventoryService.checkStock("SKU", 5)).thenReturn(true);
        when(inventoryService.reserve("SKU", 5)).thenReturn(false);

        assertThatThrownBy(() -> orderService.createOrder(1L, "SKU", 5, 100.00))
                .isInstanceOf(OrderService.StockReserveException.class);

        verify(paymentService, never()).charge(anyLong(), anyDouble());
    }
}
