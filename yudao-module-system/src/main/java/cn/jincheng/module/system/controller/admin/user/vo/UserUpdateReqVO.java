package cn.jincheng.module.system.controller.admin.user.vo;

import jakarta.validation.constraints.*;

/** 管理接口请求参数，业务归属与审计字段由服务端确定。 */
public record UserUpdateReqVO(
    @NotBlank @Size(max = 64) String displayName,
    @Positive long roleId,
    @NotNull Boolean enabled) {}
