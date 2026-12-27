package com.ouwen.cloudrive.common;

/** 当前登录用户上下文（ThreadLocal），由登录拦截器写入、请求结束清理。 */
public final class UserContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USERNAME = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId, String username) {
        USER_ID.set(userId);
        USERNAME.set(username);
    }

    public static Long getUserId() {
        Long id = USER_ID.get();
        if (id == null) {
            throw BizException.unauthorized("未登录或登录已过期");
        }
        return id;
    }

    public static String getUsername() {
        return USERNAME.get();
    }

    public static void clear() {
        USER_ID.remove();
        USERNAME.remove();
    }
}
