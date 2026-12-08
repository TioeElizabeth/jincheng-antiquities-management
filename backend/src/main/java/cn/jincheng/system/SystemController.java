package cn.jincheng.system;

import cn.jincheng.common.*;
import cn.jincheng.system.SystemViews.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** 用户、角色和审计管理，各入口独立执行权限检查。 */
@Tag(name="系统管理")
@RestController
@Validated
@RequestMapping("/api/system")
public class SystemController {
    private final SystemService service;

    public SystemController(SystemService service) {
        this.service = service;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('system:user:manage') and principal.roleId() == 1")
    public ApiResponse<PageResult<UserRow>> users(@RequestParam(defaultValue="") @Size(max=100) String keyword,
            @RequestParam(defaultValue="1") @Min(1) int page,@RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(service.users(keyword,page,size));
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('system:user:manage') and principal.roleId() == 1")
    public ApiResponse<Long> createUser(@Valid @RequestBody UserCreate req) {
        return ApiResponse.ok(service.createUser(req));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAuthority('system:user:manage') and principal.roleId() == 1")
    public ApiResponse<Void> updateUser(@PathVariable @Positive long id,@Valid @RequestBody UserEdit req) {
        service.editUser(id,req);
        return ApiResponse.ok(null);
    }

    @PutMapping("/users/{id}/password")
    @PreAuthorize("hasAuthority('system:user:manage') and principal.roleId() == 1")
    public ApiResponse<Void> resetPassword(@PathVariable @Positive long id,@Valid @RequestBody ResetReq req) {
        service.reset(id,req.newPassword());
        return ApiResponse.ok(null);
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('system:role:manage') and principal.roleId() == 1")
    public ApiResponse<List<RoleView>> roles() {
        return ApiResponse.ok(service.roles());
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('system:role:manage') and principal.roleId() == 1")
    public ApiResponse<Long> createRole(@Valid @RequestBody RoleCreate req) {
        return ApiResponse.ok(service.createRole(req));
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('system:role:manage') and principal.roleId() == 1")
    public ApiResponse<Void> updateRole(@PathVariable @Positive long id,@Valid @RequestBody RoleEdit req) {
        service.editRole(id,req);
        return ApiResponse.ok(null);
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('system:role:manage') and principal.roleId() == 1")
    public ApiResponse<List<Permission>> permissions() {
        return ApiResponse.ok(service.permissions());
    }

    @GetMapping("/audits")
    @PreAuthorize("hasAuthority('system:audit:read')")
    public ApiResponse<PageResult<AuditRow>> audits(@RequestParam(defaultValue="") @Size(max=100) String keyword,
            @RequestParam(defaultValue="1") @Min(1) int page,@RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(service.audits(keyword,page,size));
    }
}
