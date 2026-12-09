package cn.jincheng.module.system.controller.admin.user.vo;

/** 管理接口的查询结果。 */
public record UserPageItemRespVO(
    long id,
    String username,
    String displayName,
    boolean enabled,
    long roleId,
    String roleName,
    String phone,
    String email,
    String avatar,
    String sex,
    String unit,
    String remark) {}
