package com.ouwen.cloudrive.storage;

import java.io.InputStream;

import org.springframework.core.io.Resource;

/**
 * 文件存储抽象：当前为本地磁盘实现，以后可换 OSS/MinIO 而不改业务层。
 * 数据库只存 storage_key，key 为相对路径。
 */
public interface StorageService {

    /** 保存文件流，返回 storage_key。 */
    String save(InputStream input, String originalName);

    /** 按 storage_key 读取文件资源，不存在抛 404。 */
    Resource load(String storageKey);

    /** 删除物理文件（不存在时静默忽略）。 */
    void delete(String storageKey);
}
