package com.ouwen.cloudrive.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/** 分享实体：token 为公开访问凭证，提取码存 BCrypt 哈希。 */
@Data
@TableName("share")
public class Share {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long itemId;
    private String token;
    private String extractCode;
    /** 为空表示永久有效。 */
    private LocalDateTime expireAt;
    private Long downloadCount;
    private LocalDateTime createdAt;
}
