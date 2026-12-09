package cn.jincheng.module.system.service.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cn.jincheng.module.system.dal.dataobject.user.AdminUserDO;
import cn.jincheng.module.system.dal.mysql.permission.SystemAccessMapper;
import cn.jincheng.module.system.service.logger.OperateLogService;
import java.util.List;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.*;
import org.springframework.security.crypto.password.PasswordEncoder;

/** 验证已有会话在账号停用、改密和角色权限变化后的判定。 */
class SessionServiceTest {
  private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

  @SuppressWarnings("unchecked")
  private final ValueOperations<String, String> values = mock(ValueOperations.class);

  private final SystemAccessMapper mapper = mock(SystemAccessMapper.class);
  private final SessionService service =
      new SessionService(redis, mapper, mock(OperateLogService.class), mock(PasswordEncoder.class));
  private final String token = "0".repeat(64);

  @BeforeEach
  void setup() {
    when(redis.opsForValue()).thenReturn(values);
    when(values.get(startsWith("jc:session:"))).thenReturn("5:7");
  }

  private AdminUserDO account(boolean enabled, long version, long roleVersion) {
    return new AdminUserDO(
        5, "tester", "测试", enabled, "", version, 3, "录入员", "EDITOR", roleVersion, "", "", null, "未知", "", "");
  }

  @Test
  void disabledAccountAndPreviousPasswordVersionInvalidateSession() {
    when(mapper.byId(5)).thenReturn(account(false, 7, 1), account(true, 8, 1));
    assertNull(service.authenticate(token));
    assertNull(service.authenticate(token));
    verify(mapper, never()).grants(anyLong());
  }

  @Test
  void roleVersionUsesFreshGrantsOnExistingSession() {
    when(mapper.byId(5)).thenReturn(account(true, 7, 1), account(true, 7, 2));
    when(values.get("jc:perm:3:1")).thenReturn("archive:write");
    when(mapper.grants(3)).thenReturn(List.of("archive:read"));
    assertTrue(service.authenticate(token).permissions().contains("archive:write"));
    assertFalse(service.authenticate(token).permissions().contains("archive:write"));
    verify(values).set(eq("jc:perm:3:2"), eq("archive:read"), any(java.time.Duration.class));
  }

  @Test
  void logoutRemovesSameKeyUsedForAuthentication() {
    when(mapper.byId(5)).thenReturn(null);
    service.authenticate(token);
    service.logout(token);
    var key = ArgumentCaptor.forClass(String.class);
    verify(values).get(key.capture());
    verify(redis).delete(key.getValue());
    assertFalse(key.getValue().contains(token));
  }
}
