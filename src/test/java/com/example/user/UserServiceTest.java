package com.example.user;

import com.example.notification.NotificationService;
import com.example.payment.PaymentResult;
import com.example.payment.PaymentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private PaymentService paymentService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("注册成功：验证保存和通知")
    void shouldRegisterSuccessfully() {
        // Given
        UserRegistrationRequest request  = new UserRegistrationRequest();
        request.setUsername("张三");
        request.setEmail("zhangsan@example.com");
        request.setPassword("123456");

        // Stubbing: 配置 Mock 行为
        when(userRepository.existsByEmail("zhangsan@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L); // 模拟数据库生成 ID
            return user;
        });

        // When
        User result  = userService.register(request);

        // Then：验证结果
        assertThat(result ).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUsername()).isEqualTo("张三");
        assertThat(result.getPassword()).isEqualTo("HASH_123456");

        // Verify：验证交互行为
        verify(userRepository).existsByEmail("zhangsan@example.com");
        verify(userRepository).save(any(User.class));
        verify(notificationService).sendWelcomeEmail("zhangsan@example.com", "张三");

        // 确保没有多余的交互
        verifyNoMoreInteractions(userRepository, notificationService);
    }

    @Test
    @DisplayName("注册失败：邮箱已存在")
    void shouldThrowException_WhenEmailExists() {
        // Given
        UserRegistrationRequest request  = new UserRegistrationRequest();
        request.setEmail("exists@example.com");

        when(userRepository.existsByEmail("exists@example.com")).thenReturn(true);

        // When & Then
        assertThatThrownBy(() -> userService.register(request))
                .isInstanceOf(UserService.DuplicateEmailException.class)
                .hasMessageContaining("邮箱已被注册");

        // 验证: 保存和通知都不应该被调用
        verify(userRepository, never()).save(any(User.class));
        verify(notificationService, never()).sendWelcomeEmail(any(), any());
    }

    @Test
    @DisplayName("充值成功：验证支付和通知流程")
    void shouldRechargeSuccessfully() {
        // Given
        Long userId = 1L;
        double amount = 100.0;
        User user = User.builder()
                .id(userId)
                .email("user@example.com")
                .username("用户")
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(paymentService.charge(userId, amount))
                .thenReturn(PaymentResult.success("TXN-12345"));
        when(userRepository.save(any(User.class))).thenReturn(user);

        // When
        PaymentResult result = userService.recharge(userId, amount);

        // Then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getTransactionId()).isEqualTo("TXN-12345");

        // 验证通知被调用，且参数正确
        verify(notificationService).sendPaymentConfirmation("user@example.com", "TXN-12345", 100.0);
    }

    @Test
    @DisplayName("充值失败：用户不存在")
    void shouldFail_WhenUserNotFound() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.recharge(999L, 100.0))
                .isInstanceOf(UserService.UserNotFoundException.class);

        verify(paymentService, never()).charge(anyLong(), anyDouble());
    }

}
