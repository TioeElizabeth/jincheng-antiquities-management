package cn.jincheng.module.system.controller.admin.permission.vo;

import jakarta.validation.constraints.*;
import java.util.List;

/** 管理接口的查询结果。 */
public record RoleRespVO(long id, String code, String name, List<String> permissions) {}
