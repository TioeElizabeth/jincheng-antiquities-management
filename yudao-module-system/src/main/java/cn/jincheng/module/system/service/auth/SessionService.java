package cn.jincheng.module.system.service.auth;

import cn.jincheng.framework.common.exception.ServiceException;
import cn.jincheng.framework.security.core.LoginUser;
import cn.jincheng.framework.security.core.SessionResolver;
import cn.jincheng.module.system.controller.admin.auth.vo.AuthLoginReqVO;
import cn.jincheng.module.system.controller.admin.auth.vo.AuthLoginRespVO;
import cn.jincheng.module.system.dal.dataobject.user.AdminUserDO;
import cn.jincheng.module.system.dal.mysql.permission.SystemAccessMapper;
import cn.jincheng.module.system.service.logger.OperateLogService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Set;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** 随机会话句柄仅在登录时返回。Redis 只保存令牌摘要索引，各实例不保存本地会话。 */
@Service
public class SessionService implements SessionResolver {
  private final StringRedisTemplate redis;
  private final SystemAccessMapper mapper;
  private final OperateLogService audit;
  private final PasswordEncoder encoder;
  private final SecureRandom random = new SecureRandom();
  private final String dummyHash;

  public SessionService(
      StringRedisTemplate redis,
      SystemAccessMapper mapper,
      OperateLogService audit,
      PasswordEncoder encoder) {
    this.redis = redis;
    this.mapper = mapper;
    this.audit = audit;
    this.encoder = encoder;
    this.dummyHash = encoder.encode(java.util.UUID.randomUUID().toString());
  }

  public AuthLoginRespVO login(AuthLoginReqVO req) {
    AdminUserDO account = mapper.byUsername(req.username());
    boolean matches =
        req.password().getBytes(StandardCharsets.UTF_8).length <= 72
            && encoder.matches(
                req.password(), account == null ? dummyHash : account.passwordHash());
    if (!matches || account == null || !account.enabled()) {
      audit.recordAs(req.username(), "登录失败", "账号或凭证无效");
      throw new ServiceException(401, "账号或密码无效");
    }
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    String token = HexFormat.of().formatHex(bytes);
    LoginUser user = identity(account);
    audit.recordAs(account.username(), "登录", "工作台");
    redis
        .opsForValue()
        .set(key(token), account.id() + ":" + account.version(), Duration.ofHours(8));
    return new AuthLoginRespVO(token, user);
  }

  public LoginUser authenticate(String token) {
    if (token == null || !token.matches("[0-9a-f]{64}")) return null;
    String stored = redis.opsForValue().get(key(token));
    if (stored == null) return null;
    String[] fields = stored.split(":");
    AdminUserDO account = mapper.byId(Long.parseLong(fields[0]));
    if (account == null || !account.enabled() || account.version() != Long.parseLong(fields[1]))
      return null;
    return identity(account);
  }

  public void logout(String token) {
    redis.delete(key(token));
    audit.record("退出", "当前会话");
  }

  private LoginUser identity(AdminUserDO account) {
    // 权限变更与版本递增在同一事务内提交。新请求只会命中新版本，旧键由 TTL 回收。
    String key = "jc:perm:" + account.roleId() + ":" + account.roleVersion();
    String value = redis.opsForValue().get(key);
    if (value == null) {
      value = String.join(",", mapper.grants(account.roleId()));
      redis.opsForValue().set(key, value, Duration.ofMinutes(30));
    }
    Set<String> grants = value.isEmpty() ? Set.of() : Set.of(value.split(","));
    return new LoginUser(
        account.id(),
        account.username(),
        account.displayName(),
        account.roleId(),
        account.roleName(),
        grants,
        account.phone(),
        account.email(),
        account.avatar(),
        account.sex(),
        account.unit(),
        account.remark());
  }

  private String key(String token) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
      return "jc:session:" + HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
