package com.ouwen.cloudrive.service;

import com.ouwen.cloudrive.dto.ChangePasswordRequest;
import com.ouwen.cloudrive.dto.LoginRequest;
import com.ouwen.cloudrive.vo.LoginVO;
import com.ouwen.cloudrive.vo.UserVO;

/** 认证服务：登录与当前用户信息。 */
public interface AuthService {

    LoginVO login(LoginRequest request);

    UserVO me();

    /** 修改当前用户密码（改后旧 JWT 不主动失效，前端会退出登录要求重新登录）。 */
    void changePassword(ChangePasswordRequest request);
}
