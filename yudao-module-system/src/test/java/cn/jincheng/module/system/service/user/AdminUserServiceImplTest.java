package cn.jincheng.module.system.service.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cn.jincheng.framework.common.exception.ServiceException;
import cn.jincheng.framework.security.core.LoginUser;
import cn.jincheng.module.system.controller.admin.permission.vo.RoleCreateReqVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserUpdateReqVO;
import cn.jincheng.module.system.dal.dataobject.permission.RoleDO;
import cn.jincheng.module.system.dal.dataobject.user.AdminUserDO;
import cn.jincheng.module.system.dal.mysql.permission.SystemAccessMapper;
import cn.jincheng.module.system.service.logger.OperateLogService;
import cn.jincheng.module.system.service.permission.RoleServiceImpl;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AdminUserServiceImplTest {
  private final SystemAccessMapper mapper = mock(SystemAccessMapper.class);
  private final AdminUserServiceImpl service =
      new AdminUserServiceImpl(mapper, mock(PasswordEncoder.class), mock(OperateLogService.class));

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void administratorCannotModifyOwnRoleOrDisableSelf() {
    var principal = new LoginUser(2, "operator", "管理员", 1, "系统管理员", Set.of(), "", "", null, "未知", "", "");
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    var ex =
        assertThrows(
            ServiceException.class,
            () -> service.editUser(2, new UserUpdateReqVO("新名称", 1, false, "", "", null, "未知", "", "")));
    assertEquals(403, ex.status());
    verifyNoInteractions(mapper);
  }

  @Test
  void customRoleCannotGrantAccountAdministration() {
    var req = new RoleCreateReqVO("DELEGATE", "测试", Set.of("system:user:manage"));
    var ex =
        assertThrows(
            ServiceException.class,
            () -> new RoleServiceImpl(mapper, mock(OperateLogService.class)).createRole(req));
    assertEquals(403, ex.status());
    verifyNoInteractions(mapper);
  }

  @Test
  void bcryptLimitIsMeasuredInBytes() {
    assertDoesNotThrow(() -> AdminUserServiceImpl.validatePassword("文".repeat(24)));
    assertThrows(
        ServiceException.class, () -> AdminUserServiceImpl.validatePassword("文".repeat(25)));
    assertThrows(
        ServiceException.class, () -> AdminUserServiceImpl.validatePassword(" ".repeat(24)));
  }

  @Test
  void administratorMayDisableAnotherAdministratorIfAnEnabledOneRemains() {
    var operator = new LoginUser(8, "operator", "管理员", 1, "系统管理员", Set.of(), "", "", null, "未知", "", "");
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(operator, null, List.of()));
    var role = new RoleDO(1, "ADMIN", "系统管理员");
    when(mapper.role(1)).thenReturn(role);
    when(mapper.byId(9))
        .thenReturn(new AdminUserDO(9, "second", "其他管理员", true, "", 1, 1, "系统管理员", "ADMIN", 1, "", "", null, "未知", "", ""));
    when(mapper.enabledAdminCount()).thenReturn(2L, 1L);
    var change = new UserUpdateReqVO("其他管理员", 1, false, "", "", null, "未知", "", "");
    service.editUser(9, change);
    verify(mapper).updateUser(9, "其他管理员", 1, false, "", "", null, "未知", "", "");
    assertEquals(
        403, assertThrows(ServiceException.class, () -> service.editUser(9, change)).status());
    verify(mapper, times(2)).lockRole(1L);
  }
}
