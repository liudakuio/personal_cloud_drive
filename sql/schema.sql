-- 私人云盘建库建表脚本（MySQL 8）
-- 管理员账号不在此处插入，由后端首次启动时按环境变量
-- DRIVE_ADMIN_USERNAME / DRIVE_ADMIN_PASSWORD 自动创建（默认 admin / admin123）。

CREATE DATABASE IF NOT EXISTS personal_cloud_drive
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE personal_cloud_drive;

CREATE TABLE IF NOT EXISTS sys_user (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username   VARCHAR(64)  NOT NULL COMMENT '用户名',
    password   VARCHAR(255) NOT NULL COMMENT '密码（BCrypt 哈希）',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户表';

CREATE TABLE IF NOT EXISTS drive_item (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT       NOT NULL COMMENT '所属用户 id',
    parent_id     BIGINT       NOT NULL DEFAULT 0 COMMENT '父文件夹 id，0 表示根目录',
    name          VARCHAR(255) NOT NULL COMMENT '文件/文件夹名称',
    is_folder     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否文件夹：1 文件夹，0 文件',
    size          BIGINT       NOT NULL DEFAULT 0 COMMENT '文件大小（字节），文件夹为 0',
    mime_type     VARCHAR(255) NULL COMMENT 'MIME 类型，文件夹为空',
    category      VARCHAR(32)  NOT NULL DEFAULT 'other' COMMENT '分类：folder/image/document/video/audio/other',
    storage_key   VARCHAR(512) NULL COMMENT '存储 key（相对路径），文件夹为空',
    deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否在回收站：1 是，0 否',
    deleted_at    DATETIME     NULL COMMENT '移入回收站时间',
    trash_root_id BIGINT       NULL COMMENT '回收站顶层项 id（顶层项指向自身，子项指向顶层项）',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_drive_item_parent (user_id, parent_id, deleted),
    KEY idx_drive_item_search (user_id, deleted, category),
    KEY idx_drive_item_trash (user_id, deleted, trash_root_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '云盘文件/文件夹表';

CREATE TABLE IF NOT EXISTS share (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id        BIGINT       NOT NULL COMMENT '分享创建者用户 id',
    item_id        BIGINT       NOT NULL COMMENT '被分享的文件/文件夹 id',
    token          VARCHAR(64)  NOT NULL COMMENT '公开分享 token（随机串）',
    extract_code   VARCHAR(255) NULL COMMENT '提取码（BCrypt 哈希），为空表示无需提取码',
    expire_at      DATETIME     NULL COMMENT '过期时间，为空表示永久有效',
    download_count BIGINT       NOT NULL DEFAULT 0 COMMENT '下载次数',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_share_token (token),
    KEY idx_share_user (user_id),
    KEY idx_share_item (item_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '分享表';
