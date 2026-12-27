package com.ouwen.cloudrive.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 时间格式化工具：统一 yyyy-MM-dd HH:mm:ss。 */
public final class TimeUtil {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private TimeUtil() {
    }

    public static String format(LocalDateTime time) {
        return time == null ? null : time.format(FORMATTER);
    }
}
