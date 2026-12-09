package cn.jincheng.module.heritage.controller.admin.workflow.vo;

import cn.jincheng.module.heritage.enums.CaseKind;
import jakarta.validation.constraints.*;

/** 管理接口请求参数，业务归属与审计字段由服务端确定。 */
public record CaseCreateReqVO(
    @NotNull CaseKind kind,
    @NotBlank @Size(max = 160) String title,
    @NotBlank @Size(max = 2000) String description,
    @Size(max = 80) String category,
    @Size(max = 20) String severity,
    @Positive Long archiveId,
    @Size(max = 120) String newOwner,
    @Positive Long directoryId,
    @Positive Long resourceId,
    @Positive Long fileId,
    @Size(max = 160) String part) {}
