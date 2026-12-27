package com.ouwen.cloudrive.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import com.ouwen.cloudrive.common.BizException;
import com.ouwen.cloudrive.config.DriveProperties;

/** 本地磁盘存储实现：文件按日期分目录、UUID 命名存放。 */
@Service
public class LocalStorageService implements StorageService {

    private final Path baseDir;

    public LocalStorageService(DriveProperties properties) {
        this.baseDir = Path.of(properties.getStorage().getLocalDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(baseDir);
        } catch (IOException e) {
            throw new UncheckedIOException("无法创建文件存储目录: " + baseDir, e);
        }
    }

    @Override
    public String save(InputStream input, String originalName) {
        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String key = dateDir + "/" + UUID.randomUUID() + extensionOf(originalName);
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(input, target);
        } catch (IOException e) {
            throw new UncheckedIOException("文件保存失败", e);
        }
        return key;
    }

    @Override
    public Resource load(String storageKey) {
        Path path = resolve(storageKey);
        if (!Files.isRegularFile(path)) {
            throw BizException.notFound("文件不存在或已被删除");
        }
        return new FileSystemResource(path);
    }

    @Override
    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(storageKey));
        } catch (IOException ignored) {
            // 物理文件删除失败不阻塞业务，后续可人工清理
        }
    }

    /** 把 key 解析为磁盘路径，并防止 ../ 路径穿越。 */
    private Path resolve(String key) {
        Path path = baseDir.resolve(key).normalize();
        if (!path.startsWith(baseDir)) {
            throw BizException.badRequest("非法的文件路径");
        }
        return path;
    }

    private String extensionOf(String name) {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        String ext = name.substring(dot).toLowerCase();
        return ext.matches("\\.[a-z0-9]{1,10}") ? ext : "";
    }
}
