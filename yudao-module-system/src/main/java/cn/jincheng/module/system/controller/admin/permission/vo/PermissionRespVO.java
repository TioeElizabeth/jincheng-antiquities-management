package cn.jincheng.module.system.controller.admin.permission.vo;

import jakarta.validation.constraints.*;

/** 管理接口的查询结果。 */
public record PermissionRespVO(String code, String name, String kind) {}
