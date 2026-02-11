package com.example.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * @WebMvcTest：只加载 Web 层，不加载完整上下文（比 @SpringBootTest 快）
 */
@WebMvcTest(UserController.class)
public class UserControllerSpringBootTest {

    @Autowired
    private MockMvc mockMvc; // 模拟 HTTP 请求

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService; // Mock Service 层

    @Test
    @DisplayName("Controller-注册成功返回 200")
    void shouldReturn200_WhenRegisterSuccess() throws Exception {
        // Given
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setUsername("张三");
        request.setEmail("zs@example.com");
        request.setPassword("123456");

        User savedUser = User.builder().id(1L).username("张三").build();

        when(userService.register(any(UserRegistrationRequest.class))).thenReturn(savedUser);

        // When & Then
        mockMvc.perform(post("/api/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(1));

    }

    @Test
    @DisplayName("Controller-邮箱重复返回 400")
    void shouldReturn400_WhenEmailExists() throws Exception {
        // Given
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setEmail("exists@example.com");

        when(userService.register(any(UserRegistrationRequest.class)))
                .thenThrow(new UserService.DuplicateEmailException("邮箱已被注册"));

        // When & Then
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("邮箱已被注册"));
    }

}
