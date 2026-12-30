package com.zhiji.gradeflow.common;

public final class AuthContext {
    private static final ThreadLocal<AuthUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(AuthUser user) {
        HOLDER.set(user);
    }

    public static AuthUser get() {
        AuthUser user = HOLDER.get();
        if (user == null) {
            throw new BusinessException(401, "请先登录后再操作");
        }
        return user;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
