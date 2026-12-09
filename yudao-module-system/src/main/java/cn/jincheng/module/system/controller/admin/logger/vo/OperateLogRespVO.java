package cn.jincheng.module.system.controller.admin.logger.vo;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

/** 管理接口的查询结果。 */
public record OperateLogRespVO(
    long id, String username, String action, String target, LocalDateTime createdAt) {}
