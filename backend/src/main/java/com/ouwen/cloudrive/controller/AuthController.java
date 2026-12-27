package com.ouwen.cloudrive.controller;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ouwen.cloudrive.common.R;
import com.ouwen.cloudrive.dto.ChangePasswordRequest;
import com.ouwen.cloudrive.dto.LoginRequest;
import com.ouwen.cloudrive.service.AuthService;
import com.ouwen.cloudrive.vo.LoginVO;
import com.ouwen.cloudrive.vo.UserVO;

import lombok.RequiredArgsConstructor;

/** 认证接口：登录（免登录）与当前用户。 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public R<LoginVO> login(@Validated @RequestBody LoginRequest request) {
        return R.ok(authService.login(request));
    }

    @GetMapping("/me")
    public R<UserVO> me() {
        return R.ok(authService.me());
    }

    /** 修改密码（需登录）；改后前端退出登录，用新密码重新登录。 */
    @PostMapping("/change-password")
    public R<Void> changePassword(@Validated @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return R.ok();
    }
}
