package cn.jincheng.framework.security.core;

import org.springframework.security.core.context.SecurityContextHolder;

/** 仅从服务端验证的认证上下文读取身份及权限。 */
public final class CurrentUser {
  private CurrentUser() {}

  public static LoginUser get() {
    return (LoginUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
  }

  public static long id() {
    return get().id();
  }

  public static boolean has(String permission) {
    return get().permissions().contains(permission);
  }

  public static String username() {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    return auth != null && auth.getPrincipal() instanceof LoginUser u ? u.username() : "匿名";
  }
}
