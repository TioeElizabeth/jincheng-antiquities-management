package cn.jincheng.module.heritage.controller.admin.workspace.vo;

import jakarta.validation.constraints.*;

/** 管理接口请求参数，业务归属与审计字段由服务端确定。 */
public record GuardianSaveReqVO(
    @NotBlank @Size(max = 80) String name,
    @NotBlank @Size(max = 40) String district,
    @NotBlank @Size(max = 120) String unit,
    @NotBlank @Size(max = 160) String site,
    @Pattern(regexp = "[0-9 +()-]{0,30}") String phone) {}
