package cn.jincheng.framework.security.core;

import java.util.Set;

/** 当前会话主体，仅包含对调用者公开的身份与权限。 */
public record LoginUser(
    long id,
    String username,
    String displayName,
    long roleId,
    String roleName,
    Set<String> permissions) {}
