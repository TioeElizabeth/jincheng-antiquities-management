package cn.jincheng.module.system.controller.admin.permission.vo;

import jakarta.validation.constraints.*;
import java.util.Set;

/** 管理接口请求参数，业务归属与审计字段由服务端确定。 */
public record RoleCreateReqVO(
    @NotNull @Pattern(regexp = "[A-Z][A-Z0-9_]{1,39}") String code,
    @NotBlank @Size(max = 64) String name,
    @NotNull @Size(max = 200) Set<@NotBlank String> permissions) {}
