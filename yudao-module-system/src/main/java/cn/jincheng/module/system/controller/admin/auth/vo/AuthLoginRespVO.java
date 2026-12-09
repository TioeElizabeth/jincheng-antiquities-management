package cn.jincheng.module.system.controller.admin.auth.vo;

import cn.jincheng.framework.security.core.LoginUser;
import jakarta.validation.constraints.*;

/** 管理接口的查询结果。 */
public record AuthLoginRespVO(String token, LoginUser user) {}
