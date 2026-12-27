package com.ouwen.cloudrive.service;

import com.ouwen.cloudrive.dto.LoginRequest;
import com.ouwen.cloudrive.vo.LoginVO;
import com.ouwen.cloudrive.vo.UserVO;

/** 认证服务：登录与当前用户信息。 */
public interface AuthService {

    LoginVO login(LoginRequest request);

    UserVO me();
}
