package cn.jincheng.module.heritage.controller.admin.workflow.vo;

import cn.jincheng.module.heritage.enums.WorkflowAction;
import jakarta.validation.constraints.*;

/** 管理接口请求参数，业务归属与审计字段由服务端确定。 */
public record CaseActionReqVO(
    @NotNull WorkflowAction action,
    @NotBlank @Size(max = 2000) String note,
    @Size(max = 2000) String result,
    @Positive Long fileId) {}
