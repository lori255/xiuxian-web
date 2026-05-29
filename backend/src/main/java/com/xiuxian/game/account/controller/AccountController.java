package com.xiuxian.game.account.controller;

import com.xiuxian.game.account.dto.AuthResponse;
import com.xiuxian.game.account.dto.LoginRequest;
import com.xiuxian.game.account.dto.RegisterRequest;
import com.xiuxian.game.account.service.AccountService;
import com.xiuxian.game.common.web.ApiResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@RequestBody RegisterRequest request) {
        return ApiResponse.ok(accountService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@RequestBody LoginRequest request) {
        return ApiResponse.ok(accountService.login(request));
    }
}
