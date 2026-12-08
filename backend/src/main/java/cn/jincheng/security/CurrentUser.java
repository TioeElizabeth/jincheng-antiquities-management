package cn.jincheng.security;

import cn.jincheng.system.SystemViews.UserInfo;
import org.springframework.security.core.context.SecurityContextHolder;

/** 仅从服务端验证的认证上下文读取身份及权限。 */
public final class CurrentUser {
    private CurrentUser() {}

    public static UserInfo get() {
        return (UserInfo) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    public static long id() {
        return get().id();
    }

    public static boolean has(String permission) {
        return get().permissions().contains(permission);
    }

    public static String username() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof UserInfo u ? u.username() : "匿名";
    }
}
