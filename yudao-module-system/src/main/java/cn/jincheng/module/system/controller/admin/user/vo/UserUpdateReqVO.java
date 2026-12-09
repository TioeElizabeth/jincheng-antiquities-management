package cn.jincheng.module.system.controller.admin.user.vo;

import jakarta.validation.constraints.*;

/** 管理接口请求参数；角色与启用状态变更会撤销旧会话，资料变更不会。 */
public record UserUpdateReqVO(
    @NotBlank @Size(max = 64) String displayName,
    @Positive long roleId,
    @NotNull Boolean enabled,
    @Pattern(regexp = "^$|[0-9 +()-]{6,20}$") String phone,
    @Email @Size(max = 100) String email,
    @Size(max = 200000) String avatar,
    @Pattern(regexp = "男|女|未知") String sex,
    @Size(max = 120) String unit,
    @Size(max = 500) String remark) {}
