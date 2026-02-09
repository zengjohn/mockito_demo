package com.example.advanced;

import com.example.user.User;
import com.example.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

/**
 * BDDMockito：Given/When/Then 风格，可读性更强
 */
@ExtendWith(MockitoExtension.class)
public class BDDMockitoTest {
    @Mock
    private UserRepository userRepository;

    @Test
    void shouldFindUser_BDDStyle() {
        // Given
        User expectedUser = User.builder()
                .id(1L)
                .username("张三")
                .build();
        given(userRepository.findById(1L)).willReturn(Optional.of(expectedUser));

        // When
        Optional<User> result = userRepository.findById(1L);

        // Then
        assertThat(result).isPresent();
        assertThat(result.get().getUsername()).isEqualTo("张三");

        // Then（验证）
        then(userRepository).should().findById(1L);
        then(userRepository).shouldHaveNoMoreInteractions();
    }

    @Test
    void shouldThrowException_BDDStyle() {
        // Given
        given(userRepository.findById(any()))
            .willThrow(new RuntimeException("数据库连接失败"));

        // When & Then
        assertThatThrownBy(() ->  userRepository.findById(1L))
            .hasMessage("数据库连接失败");

        then(userRepository).should().findById(1L);
    }
}
