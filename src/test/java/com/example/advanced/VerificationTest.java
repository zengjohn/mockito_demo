package com.example.advanced;

import com.example.notification.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * 复杂验证模式
 */
@ExtendWith(MockitoExtension.class)
public class VerificationTest {

    @Mock
    private NotificationService notificationService;

    @Test
    void shouldVerifyExactTimes() {
        // 验证精确次数
        notificationService.sendWelcomeEmail("a@example.com", "A");
        notificationService.sendWelcomeEmail("b@example.com", "B");
        notificationService.sendWelcomeEmail("c@example.com", "C");

        verify(notificationService, times(3)).sendWelcomeEmail(anyString(), anyString());
        verify(notificationService, atLeast(2)).sendWelcomeEmail(anyString(), anyString());
        verify(notificationService, atMost(5)).sendWelcomeEmail(anyString(), anyString());
    }

    @Test
    void shouldVerifyNever() {
        // 验证从未调用
        verify(notificationService, never()).sendPaymentConfirmation(anyString(), anyString(), anyDouble());
    }

    @Test
    void shouldVerifyOrder() {
        // 验证调用顺序
        notificationService.sendWelcomeEmail("user@example.com", "User");
        notificationService.sendPaymentConfirmation("user@example.com", "TXN-1", 100.0);

        InOrder inOrder = inOrder(notificationService);
        inOrder.verify(notificationService).sendWelcomeEmail("user@example.com", "User");
        inOrder.verify(notificationService).sendPaymentConfirmation("user@example.com", "TXN-1", 100.0);
    }

    @Test
    void shouldVerifyTimeout() {
        // 异步方法验证超时（毫秒）
        // verify(notificationService, timeout(100)).sendAsyncEmail(any());
    }

    @Test
    void shouldVerifyNoInteractions() {
        // 验证完全没有交互
        verifyNoInteractions(notificationService);

        // 或验证无更多交互（已验证过的不再算）
        // verifyNoMoreInteractions(notificationService);
    }

}
