package com.zhiji.gradeflow.controller;

import com.zhiji.gradeflow.common.ApiResponse;
import com.zhiji.gradeflow.dto.ChangePasswordRequest;
import com.zhiji.gradeflow.dto.LoginRequest;
import com.zhiji.gradeflow.dto.RegisterRequest;
import com.zhiji.gradeflow.dto.UpdateProfileRequest;
import com.zhiji.gradeflow.service.AuthService;
import com.zhiji.gradeflow.vo.LoginResponse;
import com.zhiji.gradeflow.vo.ProfileView;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("登录成功", authService.login(request));
    }

    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ApiResponse.ok("注册申请已提交，请等待教务管理员审核", null);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.ok("已安全退出", null);
    }

    @GetMapping("/me")
    public ApiResponse<ProfileView> me() {
        return ApiResponse.ok(authService.currentProfile());
    }

    @PutMapping("/profile")
    public ApiResponse<ProfileView> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok("个人资料已更新", authService.updateProfile(request));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return ApiResponse.ok("密码修改成功，请使用新密码登录", null);
    }
}
