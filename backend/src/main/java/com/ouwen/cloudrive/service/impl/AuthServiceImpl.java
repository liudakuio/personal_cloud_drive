package com.ouwen.cloudrive.service.impl;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ouwen.cloudrive.common.BizException;
import com.ouwen.cloudrive.common.UserContext;
import com.ouwen.cloudrive.dto.ChangePasswordRequest;
import com.ouwen.cloudrive.dto.LoginRequest;
import com.ouwen.cloudrive.entity.SysUser;
import com.ouwen.cloudrive.mapper.SysUserMapper;
import com.ouwen.cloudrive.security.JwtUtil;
import com.ouwen.cloudrive.service.AuthService;
import com.ouwen.cloudrive.vo.LoginVO;
import com.ouwen.cloudrive.vo.UserVO;

import lombok.RequiredArgsConstructor;

/** 认证服务实现：BCrypt 校验密码，签发 JWT。 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper sysUserMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public LoginVO login(LoginRequest request) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername().trim()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw BizException.unauthorized("用户名或密码错误");
        }
        return new LoginVO(jwtUtil.createToken(user.getId(), user.getUsername()), user.getUsername());
    }

    @Override
    public UserVO me() {
        return new UserVO(UserContext.getUsername());
    }

    @Override
    public void changePassword(ChangePasswordRequest request) {
        SysUser user = sysUserMapper.selectById(UserContext.getUserId());
        if (user == null) {
            throw BizException.unauthorized("未登录或登录已过期");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw BizException.badRequest("旧密码不正确");
        }
        if (request.getNewPassword().equals(request.getOldPassword())) {
            throw BizException.badRequest("新密码不能与旧密码相同");
        }
        // 只更新密码哈希；旧 JWT 不做黑名单失效，前端改完主动退出重新登录。
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(java.time.LocalDateTime.now());
        sysUserMapper.updateById(user);
    }
}
