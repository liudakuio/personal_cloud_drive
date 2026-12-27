package com.ouwen.cloudrive.common;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.ouwen.cloudrive.entity.DriveItem;

/** 文件流响应工具：下载 attachment / 预览 inline，文件名做 UTF-8 编码。 */
public final class FileResponseUtil {

    private FileResponseUtil() {
    }

    public static ResponseEntity<Resource> fileResponse(DriveItem item, Resource resource, boolean inline) {
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (item.getMimeType() != null && !item.getMimeType().isBlank()) {
            try {
                mediaType = MediaType.parseMediaType(item.getMimeType());
            } catch (Exception ignored) {
                // MIME 不合法时回退为 octet-stream
            }
        }
        ContentDisposition disposition = (inline
                ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(item.getName(), StandardCharsets.UTF_8)
                .build();
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString());
        if (item.getSize() != null) {
            builder.contentLength(item.getSize());
        }
        return builder.body(resource);
    }
}
