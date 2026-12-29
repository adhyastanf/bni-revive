package com.belajar.bnirevive.controller;

import com.belajar.bnirevive.dto.auth.CurrentUserResponse;
import com.belajar.bnirevive.dto.auth.LoginRequest;
import com.belajar.bnirevive.dto.auth.RefreshTokenRequest;
import com.belajar.bnirevive.security.AuthTokenResponse;
import com.belajar.bnirevive.service.impl.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/login")
    public AuthTokenResponse employeeLogin(@RequestBody @Valid LoginRequest request) {
        return authService.employeeLogin(request);
    }

    @PostMapping("/merchant/login")
    public AuthTokenResponse merchantLogin(@RequestBody @Valid LoginRequest request) {
        return authService.merchantLogin(request);
    }

    @PostMapping("/refresh")
    public AuthTokenResponse refresh(@RequestBody @Valid RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @GetMapping("/me")
    public CurrentUserResponse currentUser() {
        return authService.currentUser();
    }
}
