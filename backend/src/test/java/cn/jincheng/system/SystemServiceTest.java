package cn.jincheng.system;

import cn.jincheng.common.BizException;
import cn.jincheng.system.SystemViews.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class SystemServiceTest {
    private final SystemMapper mapper = mock(SystemMapper.class);
    private final SystemService service = new SystemService(mapper,mock(PasswordEncoder.class),mock(AuditService.class));

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void administratorCannotModifyOwnRoleOrDisableSelf() {
        var principal = new UserInfo(2,"operator","管理员",1,"系统管理员",Set.of());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal,null,List.of()));
        var ex = assertThrows(BizException.class,() -> service.editUser(2,new UserEdit("新名称",1,false)));
        assertEquals(403,ex.status());
        verifyNoInteractions(mapper);
    }

    @Test
    void customRoleCannotGrantAccountAdministration() {
        var req = new RoleCreate("DELEGATE","测试",Set.of("system:user:manage"));
        var ex = assertThrows(BizException.class,() -> service.createRole(req));
        assertEquals(403,ex.status());
        verifyNoInteractions(mapper);
    }

    @Test
    void bcryptLimitIsMeasuredInBytes() {
        assertDoesNotThrow(() -> SystemService.validatePassword("文".repeat(24)));
        assertThrows(BizException.class,() -> SystemService.validatePassword("文".repeat(25)));
        assertThrows(BizException.class,() -> SystemService.validatePassword(" ".repeat(24)));
    }

    @Test
    void administratorMayDisableAnotherAdministratorIfAnEnabledOneRemains() {
        var operator = new UserInfo(8,"operator","管理员",1,"系统管理员",Set.of());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(operator,null,List.of()));
        var role = new RoleRow(1,"ADMIN","系统管理员");
        when(mapper.role(1)).thenReturn(role);
        when(mapper.byId(9)).thenReturn(new Account(9,"second","其他管理员",true,"",1,1,"系统管理员","ADMIN",1));
        when(mapper.enabledAdminCount()).thenReturn(2L,1L);
        var change = new UserEdit("其他管理员",1,false);
        service.editUser(9,change);
        verify(mapper).updateUser(9,"其他管理员",1,false);
        assertEquals(403,assertThrows(BizException.class,() -> service.editUser(9,change)).status());
        verify(mapper,times(2)).lockRole(1L);
    }
}
