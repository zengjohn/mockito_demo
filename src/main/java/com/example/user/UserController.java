package com.example.user;

import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@AllArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody UserRegistrationRequest request) {
        try {
            User user = userService.register(request);
            return ResponseEntity.ok(new ApiResponse(true, "注册成功", user.getId()));
        } catch (UserService.DuplicateEmailException e) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUser(@PathVariable Long id) {
        // 简化实现，实际应该调用 Service
        return ResponseEntity.ok(new ApiResponse(true, "查询成功", id));
    }

    public record ApiResponse(boolean success, String message, Object data) {}
}