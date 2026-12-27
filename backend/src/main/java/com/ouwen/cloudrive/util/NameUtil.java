package com.ouwen.cloudrive.util;

import java.util.Set;

import com.ouwen.cloudrive.common.BizException;

/** 名称校验与同目录重名自动加 (1)(2) 后缀。 */
public final class NameUtil {

    private NameUtil() {
    }

    /** 校验并返回 trim 后的名称。 */
    public static String validate(String name) {
        if (name == null || name.isBlank()) {
            throw BizException.badRequest("名称不能为空");
        }
        String trimmed = name.trim();
        if (trimmed.length() > 255) {
            throw BizException.badRequest("名称不能超过 255 个字符");
        }
        if (trimmed.contains("/") || trimmed.contains("\\")) {
            throw BizException.badRequest("名称不能包含 / 或 \\");
        }
        return trimmed;
    }

    /** 若名称已被占用，依次尝试 name(1)、name(2)…（文件保留扩展名）。 */
    public static String unique(String name, boolean isFolder, Set<String> existingNames) {
        if (!existingNames.contains(name)) {
            return name;
        }
        String base = name;
        String ext = "";
        if (!isFolder) {
            int dot = name.lastIndexOf('.');
            if (dot > 0) {
                base = name.substring(0, dot);
                ext = name.substring(dot);
            }
        }
        for (int i = 1; ; i++) {
            String suffix = "(" + i + ")";
            String trimmedBase = base.length() + suffix.length() + ext.length() > 255
                    ? base.substring(0, 255 - suffix.length() - ext.length()) : base;
            String candidate = trimmedBase + suffix + ext;
            if (!existingNames.contains(candidate)) {
                return candidate;
            }
        }
    }
}
