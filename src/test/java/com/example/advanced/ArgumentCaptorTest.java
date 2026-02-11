package com.example.advanced;

import com.example.notification.NotificationService;
import com.example.user.User;
import com.example.user.UserRegistrationRequest;
import com.example.user.UserRepository;
import com.example.user.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * ArgumentCaptor：捕获并验证方法参数
 */
@ExtendWith(MockitoExtension.class)
public class ArgumentCaptorTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private UserService userService;

    @Captor
    private ArgumentCaptor<User> userCaptor;  // 注解方式声明

    @Captor
    private ArgumentCaptor<String> emailCaptor;

    @Captor
    private ArgumentCaptor<String> usernameCaptor;

    @Test
    @DisplayName("捕获保存的用户对象：验证密码加密")
    void shouldCaptureSavedUser() {
        // Given
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setUsername("张三");
        request.setEmail("zhangsan@example.com");
        request.setPassword("123456");

        given(userRepository.existsByEmail(any())).willReturn(false);
        given(userRepository.save(any(User.class))).willAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });

        // When
        userService.register(request);

        // Then：捕获 save 方法的参数
        verify(userRepository).save(userCaptor.capture());
        User capturedUser = userCaptor.getValue();

        // 详细验证捕获的对象
        assertThat(capturedUser).isNotNull();
        assertThat(capturedUser.getUsername()).isEqualTo("张三");
        assertThat(capturedUser.getEmail()).isEqualTo("zhangsan@example.com");
        assertThat(capturedUser.getPassword()).isEqualTo("HASH_123456"); // 验证密码被加密
        assertThat(capturedUser.getActive()).isTrue();
    }

    @Test
    @DisplayName("捕获多个参数：验证通知邮件内容")
    void shouldCaptureNotificationParameters() {
        // Given
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setUsername("李四");
        request.setEmail("lisi@example.com");
        request.setPassword("password");

        given(userRepository.existsByEmail(any())).willReturn(false);
        given(userRepository.save(any())).willAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(2L);
            return user;
        });

        // When
        userService.register(request);

        // Then：分别捕获两个参数
        verify(notificationService).sendWelcomeEmail(emailCaptor.capture(), usernameCaptor.capture());
        String capturedEmail = emailCaptor.getValue();
        String capturedUsername = usernameCaptor.getValue();
        assertThat(capturedEmail).isEqualTo("lisi@example.com");
        assertThat(capturedUsername).isEqualTo("李四");
    }

    @Test
    @DisplayName("捕获多次调用：验证批量操作")
    void shouldCaptureMultipleCalls() {
        // Given：模拟多次保存
        given(userRepository.existsByEmail(any())).willReturn(false);
        given(userRepository.save(any(User.class))).willAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(System.currentTimeMillis()); // 模拟不同 ID
            return user;
        });

        // When：执行多次注册
        UserRegistrationRequest request1 = createRequest("用户1", "user1@test.com");
        UserRegistrationRequest request2 = createRequest("用户2", "user2@test.com");

        userService.register(request1);
        userService.register(request2);

        // Then：捕获所有调用
        verify(userRepository, times(2)).save(userCaptor.capture());

        // 获取所有捕获的值
        var allSavedUsers = userCaptor.getAllValues();
        assertThat(allSavedUsers).hasSize(2);
        assertThat(allSavedUsers.get(0).getUsername()).isEqualTo("用户1");
        assertThat(allSavedUsers.get(1).getUsername()).isEqualTo("用户2");

        // 验证所有用户的密码都被加密
        assertThat(allSavedUsers).allMatch(u -> u.getPassword().startsWith("HASH_"));
    }

    @Test
    @DisplayName("方式2：手动创建 ArgumentCaptor（不用注解）")
    void shouldCreateCaptorManually() {
        // 手动创建（适合偶尔使用）
        ArgumentCaptor<User> manualCaptor = ArgumentCaptor.forClass(User.class);

        // Given
        UserRegistrationRequest request = createRequest("王五", "wangwu@test.com");
        given(userRepository.existsByEmail(any())).willReturn(false);
        given(userRepository.save(any())).willAnswer(inv -> {
            User user = inv.getArgument(0);
            user.setId(3L);
            return user;
        });

        // When
        userService.register(request);

        // Then
        verify(userRepository).save(manualCaptor.capture());
        assertThat(manualCaptor.getValue().getUsername()).isEqualTo("王五");
    }

    // 辅助方法
    private UserRegistrationRequest createRequest(String username, String email) {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setUsername(username);
        request.setEmail(email);
        request.setPassword("password");
        return request;
    }

}
