package cn.jincheng.module.system.dal.dataobject.user;

/** 认证查询的内部持久化投影，密码摘要不会进入登录响应。 */
public record AdminUserDO(
    long id,
    String username,
    String displayName,
    boolean enabled,
    String passwordHash,
    long version,
    long roleId,
    String roleName,
    String roleCode,
    long roleVersion,
    String phone,
    String email,
    String avatar,
    String sex,
    String unit,
    String remark) {}
