package com.ouwen.cloudrive.util;

import java.util.Set;

/** 按 MIME / 扩展名把文件归类为 image/document/video/audio/other。 */
public final class CategoryUtil {

    private static final Set<String> IMAGE_EXT = Set.of(
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "ico", "heic", "avif", "tiff");
    private static final Set<String> VIDEO_EXT = Set.of(
            "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v", "mpg", "mpeg", "ts");
    private static final Set<String> AUDIO_EXT = Set.of(
            "mp3", "wav", "flac", "aac", "ogg", "m4a", "wma", "opus", "aiff");
    private static final Set<String> DOCUMENT_EXT = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "rtf",
            "odt", "ods", "odp", "epub", "log", "json", "xml");

    private CategoryUtil() {
    }

    public static String categorize(String mimeType, String fileName) {
        if (mimeType != null && !mimeType.isBlank()
                && !"application/octet-stream".equalsIgnoreCase(mimeType)) {
            String mime = mimeType.toLowerCase();
            if (mime.startsWith("image/")) {
                return "image";
            }
            if (mime.startsWith("video/")) {
                return "video";
            }
            if (mime.startsWith("audio/")) {
                return "audio";
            }
            if (mime.startsWith("text/") || mime.contains("pdf") || mime.contains("msword")
                    || mime.contains("officedocument") || mime.contains("ms-excel")
                    || mime.contains("ms-powerpoint") || mime.contains("opendocument")) {
                return "document";
            }
        }
        String ext = extension(fileName);
        if (IMAGE_EXT.contains(ext)) {
            return "image";
        }
        if (VIDEO_EXT.contains(ext)) {
            return "video";
        }
        if (AUDIO_EXT.contains(ext)) {
            return "audio";
        }
        if (DOCUMENT_EXT.contains(ext)) {
            return "document";
        }
        return "other";
    }

    /** 扩展名推断 MIME（上传时浏览器未给出或为 octet-stream 时兜底）。 */
    public static String guessMimeType(String fileName, String given) {
        if (given != null && !given.isBlank() && !"application/octet-stream".equalsIgnoreCase(given)) {
            return given;
        }
        return switch (extension(fileName)) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            case "svg" -> "image/svg+xml";
            case "bmp" -> "image/bmp";
            case "pdf" -> "application/pdf";
            case "txt", "log" -> "text/plain";
            case "md" -> "text/markdown";
            case "csv" -> "text/csv";
            case "json" -> "application/json";
            case "mp4", "m4v" -> "video/mp4";
            case "webm" -> "video/webm";
            case "mov" -> "video/quicktime";
            case "mp3" -> "audio/mpeg";
            case "wav" -> "audio/wav";
            case "flac" -> "audio/flac";
            case "ogg" -> "audio/ogg";
            case "m4a" -> "audio/mp4";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls" -> "application/vnd.ms-excel";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "ppt" -> "application/vnd.ms-powerpoint";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            default -> "application/octet-stream";
        };
    }

    public static String extension(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase();
    }
}
