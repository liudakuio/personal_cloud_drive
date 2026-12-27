package com.ouwen.cloudrive.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 登录返回：token 与用户名。 */
@Data
@AllArgsConstructor
public class LoginVO {
    private String token;
    private String username;
}
