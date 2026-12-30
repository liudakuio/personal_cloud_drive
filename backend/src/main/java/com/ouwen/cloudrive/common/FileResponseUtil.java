package com.ouwen.cloudrive.common;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.InputStream;

import com.ouwen.cloudrive.entity.DriveItem;

/** 文件流响应工具：下载 attachment / 预览 inline / 视频 Range 分段流式播放。 */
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

    /**
     * 视频/音频流式播放：支持 HTTP Range 分段请求，浏览器边下边播、可拖动进度，
     * 大文件不用整文件下载完。无 Range 时返回全量并声明 Accept-Ranges。
     */
    public static ResponseEntity<StreamingResponseBody> streamResponse(
            DriveItem item, Resource resource, String rangeHeader) throws java.io.IOException {
        long total = resource.contentLength();
        long start = 0;
        long end = total - 1;
        boolean partial = false;
        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            String spec = rangeHeader.substring(6).split(",")[0].trim();
            int dash = spec.indexOf('-');
            if (dash >= 0) {
                String a = spec.substring(0, dash).trim();
                String b = spec.substring(dash + 1).trim();
                if (!a.isEmpty()) start = Long.parseLong(a);
                if (!b.isEmpty()) end = Math.min(Long.parseLong(b), total - 1);
                if (a.isEmpty() && !b.isEmpty()) { // 后缀范围 bytes=-N
                    start = Math.max(0, total - Long.parseLong(b));
                    end = total - 1;
                }
                partial = true;
            }
        }
        if (start > end || start >= total) {
            return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                    .header(HttpHeaders.CONTENT_RANGE, "bytes */" + total).build();
        }
        final long from = start;
        final long length = end - start + 1;
        StreamingResponseBody body = out -> {
            try (InputStream in = resource.getInputStream()) {
                in.skipNBytes(from);
                byte[] buf = new byte[64 * 1024];
                long remaining = length;
                while (remaining > 0) {
                    int n = in.read(buf, 0, (int) Math.min(buf.length, remaining));
                    if (n < 0) break;
                    out.write(buf, 0, n);
                    remaining -= n;
                }
                out.flush();
            }
        };
        ResponseEntity.BodyBuilder builder = ResponseEntity
                .status(partial ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK)
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .contentLength(length);
        if (partial) {
            builder.header(HttpHeaders.CONTENT_RANGE,
                    "bytes " + start + "-" + end + "/" + total);
        }
        if (item.getMimeType() != null && !item.getMimeType().isBlank()) {
            try { builder.contentType(MediaType.parseMediaType(item.getMimeType())); }
            catch (Exception ignored) { }
        }
        return builder.body(body);
    }
}
