package com.ouwen.cloudrive.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ouwen.cloudrive.entity.SysUser;
import com.ouwen.cloudrive.mapper.SysUserMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** 启动初始化：sys_user 为空时按环境变量创建管理员（默认 admin/admin123）。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final SysUserMapper sysUserMapper;
    private final DriveProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        Long count = sysUserMapper.selectCount(new LambdaQueryWrapper<>());
        if (count != null && count > 0) {
            return;
        }
        SysUser admin = new SysUser();
        admin.setUsername(properties.getAdmin().getUsername());
        admin.setPassword(new BCryptPasswordEncoder().encode(properties.getAdmin().getPassword()));
        sysUserMapper.insert(admin);
        log.warn("已创建默认管理员账号 {}，请尽快通过环境变量 DRIVE_ADMIN_PASSWORD 修改默认密码", admin.getUsername());
    }
}
