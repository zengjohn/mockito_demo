package com.example.user;

import com.example.notification.NotificationService;
import com.example.payment.PaymentResult;
import com.example.payment.PaymentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Spring Boot 集成测试：使用 @MockBean 替换 Spring 容器中的 Bean
 */
@SpringBootTest
@ActiveProfiles("test")
public class UserServiceSpringBootTest {
    @Autowired
    private UserService userService; // 真实的 Service

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private NotificationService notificationService;

    @Test
    @DisplayName("SpringBoot-注册成功：验证完整流程")
    void shouldRegisterUserSuccessfully() {
        // Given
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setUsername("张三");
        request.setEmail("zhangsan@example.com");
        request.setPassword("123456");

        when(userRepository.existsByEmail("zhangsan@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });

        // When
        User result = userService.register(request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getPassword()).isEqualTo("HASH_123456");

        // 验证通知服务被调用
        verify(notificationService).sendWelcomeEmail("zhangsan@example.com", "张三");
    }

    @Test
    @DisplayName("SpringBoot-充值成功：验证支付和通知")
    void shouldRechargeSuccessfully() {
        // Given
        Long userId = 1L;
        double amount = 100.00;

        User user = User.builder()
                .id(userId)
                .email("user@example.com")
                .username("测试用户")
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(paymentService.charge(userId, amount))
                .thenReturn(PaymentResult.success("TXN-SPRING-001"));

        // When
        PaymentResult result = userService.recharge(userId, amount);

        // Then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getTransactionId()).isEqualTo("TXN-SPRING-001");

        // 验证支付服务被调用
        verify(paymentService).charge(userId, amount);

        // 验证通知服务被调用，且参数正确
        verify(notificationService).sendPaymentConfirmation(
                eq("user@example.com"),
                eq("TXN-SPRING-001"),
                eq(100.0)
        );

    }

    @Test
    @DisplayName("SpringBoot-支付失败：验证不发送通知")
    void shouldNotSendNotification_WhenPaymentFails() {
        // Given
        User user = User.builder()
                .id(1L)
                .email("user@example.com")
                .username("测试用户")
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(paymentService.charge(1L, 50.0))
            .thenReturn(PaymentResult.fail("余额不足"));

        // When
        PaymentResult result = userService.recharge(1L, 50.0);

        // Then
        assertThat(result.isSuccess()).isFalse();

        // 关键验证：支付失败时不应发送确认邮件
        verify(notificationService, never()).sendPaymentConfirmation(anyString(), anyString(), anyDouble());
        verify(userRepository, never()).save(any()); // // 也不应保存用户状态
    }


}
