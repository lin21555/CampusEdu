package com.edu.course.controller;

import com.edu.course.common.Result;
import com.edu.course.dto.LoginRequest;
import com.edu.course.dto.RegisterRequest;
import com.edu.course.service.AuthService;
import com.edu.course.util.SecurityUtil;
import com.edu.course.vo.LoginResponse;
import com.edu.course.vo.UserInfoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 认证相关接口
 * - POST /api/auth/login   用户名密码登录
 * - POST /api/auth/register 学生自助注册
 * - GET  /api/auth/me      当前用户信息
 */
@Tag(name = "认证", description = "登录、注册、当前用户")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "用户名密码登录")
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return Result.success(authService.login(req));
    }

    @Operation(summary = "学生自助注册")
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest req) {
        authService.register(req);
        return Result.success();
    }

    @Operation(summary = "获取当前登录用户信息")
    @GetMapping("/me")
    public Result<UserInfoVO> me() {
        return Result.success(authService.me(SecurityUtil.currentUserId()));
    }
}
