package com.example.agri.controller;

import com.example.agri.common.Result;
import com.example.agri.dto.request.LoginRequest;
import com.example.agri.dto.request.RegisterRequest;
import com.example.agri.dto.response.LoginResponse;
import com.example.agri.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @GetMapping("/current")
    public Result<LoginResponse> current(@RequestHeader("Authorization") String authorization) {
        return Result.ok(authService.current(authorization.replaceFirst("Bearer ", "")));
    }
}
