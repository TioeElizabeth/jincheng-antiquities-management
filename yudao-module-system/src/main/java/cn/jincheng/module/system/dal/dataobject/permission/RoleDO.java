package cn.jincheng.module.system.dal.dataobject.permission;

import jakarta.validation.constraints.*;

/** 角色表的基础查询投影。 */
public record RoleDO(long id, String code, String name) {}
