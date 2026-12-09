package cn.jincheng.module.system.controller.admin.auth.vo;

import jakarta.validation.constraints.*;

/** 管理接口请求参数，业务归属与审计字段由服务端确定。 */
public record AuthPasswordUpdateReqVO(
    @NotBlank @Size(max = 72) String oldPassword,
    @NotNull @Size(min = 12, max = 72) String newPassword) {}
