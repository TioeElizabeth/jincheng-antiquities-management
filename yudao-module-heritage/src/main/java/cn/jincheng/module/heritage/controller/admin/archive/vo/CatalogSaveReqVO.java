package cn.jincheng.module.heritage.controller.admin.archive.vo;

import jakarta.validation.constraints.*;

/** 管理接口请求参数，业务归属与审计字段由服务端确定。 */
public record CatalogSaveReqVO(
    @NotBlank @Size(max = 80) String name,
    @Size(max = 500) String description,
    @Positive Long parentId) {}
