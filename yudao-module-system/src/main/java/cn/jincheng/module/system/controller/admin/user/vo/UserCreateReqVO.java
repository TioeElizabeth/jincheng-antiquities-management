package cn.jincheng.module.system.controller.admin.user.vo;

import jakarta.validation.constraints.*;

/** 管理接口请求参数，业务归属与审计字段由服务端确定。 */
public record UserCreateReqVO(
    @NotNull @Pattern(regexp = "[a-zA-Z0-9_.-]{3,40}") String username,
    @NotBlank @Size(max = 64) String displayName,
    @NotNull @Size(min = 12, max = 72) String password,
    @Positive long roleId,
    @NotNull Boolean enabled,
    @Pattern(regexp = "^$|[0-9 +()-]{6,20}$") String phone,
    @Email @Size(max = 100) String email,
    @Size(max = 200000) String avatar,
    @Pattern(regexp = "男|女|未知") String sex,
    @Size(max = 120) String unit,
    @Size(max = 500) String remark) {}
