package com.example.user;

import com.example.notification.NotificationService;
import com.example.payment.PaymentResult;
import com.example.payment.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PaymentService paymentService;
    private final NotificationService notificationService;

    /**
     * 用户注册: 检查邮箱唯一性 -> 保存用户 -> 发送欢迎邮件
     */
    public User register(UserRegistrationRequest request) {
        // 验证邮箱是否已存在
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("邮箱已被注册: " + request.getEmail());
        }

        // 创建用户
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(hashPassword(request.getPassword()))
                .active(true)
                .build();

        User savedUser = userRepository.save(user);

        // 发送欢迎邮件
        notificationService.sendWelcomeEmail(savedUser.getEmail(),
                savedUser.getUsername());
        return savedUser;
    }

    /**
     * 用户充值: 验证用户 -> 调用支付 -> 更新余额 -> 发送通知
     */
    public PaymentResult recharge(Long userId, double amount) {
        User user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException("用户不存在: " + userId));

        PaymentResult result = paymentService.charge(userId, amount);

        if (result.isSuccess()) {
            // 更新用户状态(模拟)
            user.setActive(true);
            userRepository.save(user);

            // 发送支付确认
            notificationService.sendPaymentConfirmation(
                    user.getEmail(),
                    result.getTransactionId(),
                    amount
            );
        }

        return result;
    }

    /**
     * 批量删除: 验证存在性 -> 删除 -> 记录日志
     */
    public int deleteInactiveUsers() {
        // 模拟查询所有非活跃用户
        return 0;
    }

    private String hashPassword(String password) {
        return "HASH_" + password; // 简化实现
    }

    // 自定义异常
    public static class DuplicateEmailException extends RuntimeException {
        public DuplicateEmailException(String message) {
            super(message);
        }
    }

    public static class UserNotFoundException extends RuntimeException {
        public UserNotFoundException(String message) {
            super(message);
        }
    }

}
