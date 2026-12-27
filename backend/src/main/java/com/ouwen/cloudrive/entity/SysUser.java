package com.ouwen.cloudrive.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/** 用户实体（单用户私人云盘，保留用户表方便以后扩展）。 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    /** BCrypt 哈希。 */
    private String password;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
