package cn.jincheng.module.system.controller.admin.user.vo;

import jakarta.validation.constraints.*;

/** 本人资料请求；不包含角色、启用状态和密码，避免自助入口扩大权限。 */
public record ProfileUpdateReqVO(
    @NotBlank @Size(max = 64) String displayName,
    @Pattern(regexp = "^$|[0-9 +()-]{6,20}$") String phone,
    @Email @Size(max = 100) String email,
    @Size(max = 200000) String avatar,
    @Pattern(regexp = "男|女|未知") String sex,
    @Size(max = 120) String unit,
    @Size(max = 500) String remark) {}
