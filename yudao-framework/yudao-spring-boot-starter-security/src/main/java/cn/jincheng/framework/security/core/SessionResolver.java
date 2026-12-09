package cn.jincheng.framework.security.core;

/** 安全过滤器只依赖身份校验契约，数据库授权与 Redis 会话由系统模块实现。 */
public interface SessionResolver {
  LoginUser authenticate(String token);
}
