package cn.jincheng.module.system.controller.admin.user.vo;

import jakarta.validation.constraints.*;

/** 管理接口的查询结果。 */
public record UserPageItemRespVO(
    long id, String username, String displayName, boolean enabled, long roleId, String roleName) {}
