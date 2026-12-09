package com.campusmind.controller;

import com.campusmind.common.ApiResponse;
import com.campusmind.common.Param;
import com.campusmind.service.AuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        String username = Param.requireStr(body, "username", "用户名");
        String password = Param.requireStr(body, "password", "密码");
        return ApiResponse.ok(authService.login(username, password));
    }

    @PostMapping("/register")
    public ApiResponse<Map<String, Object>> register(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(authService.register(body));
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me() {
        return ApiResponse.ok(authService.me());
    }

    @PutMapping("/profile")
    public ApiResponse<Map<String, Object>> profile(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(authService.profile(body));
    }

    @PutMapping("/password")
    public ApiResponse<Void> password(@RequestBody Map<String, Object> body) {
        authService.password(body);
        return ApiResponse.ok();
    }
}
