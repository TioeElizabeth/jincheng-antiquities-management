package cn.jincheng.module.system.controller.admin.auth.vo;

import jakarta.validation.constraints.*;

/** 管理接口请求参数，业务归属与审计字段由服务端确定。 */
public record AuthLoginReqVO(
    @NotBlank @Size(max = 40) String username, @NotBlank @Size(max = 72) String password) {}
