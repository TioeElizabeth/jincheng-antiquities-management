package cn.jincheng.module.system.controller.admin.permission;

import cn.jincheng.framework.common.pojo.CommonResult;
import cn.jincheng.module.system.controller.admin.permission.vo.PermissionRespVO;
import cn.jincheng.module.system.controller.admin.permission.vo.RoleCreateReqVO;
import cn.jincheng.module.system.controller.admin.permission.vo.RoleRespVO;
import cn.jincheng.module.system.controller.admin.permission.vo.RoleUpdateReqVO;
import cn.jincheng.module.system.service.permission.RoleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** 角色与权限管理接口，独立校验管理权限。 */
@Tag(name = "角色与权限")
@RestController
@Validated
@RequestMapping("/api/system")
public class RoleController {
  private final RoleService service;

  public RoleController(RoleService service) {
    this.service = service;
  }

  @GetMapping("/roles")
  @PreAuthorize("hasAuthority('system:role:manage') and principal.roleId() == 1")
  public CommonResult<List<RoleRespVO>> roles() {
    return CommonResult.ok(service.roles());
  }

  @PostMapping("/roles")
  @PreAuthorize("hasAuthority('system:role:manage') and principal.roleId() == 1")
  public CommonResult<Long> createRole(@Valid @RequestBody RoleCreateReqVO req) {
    return CommonResult.ok(service.createRole(req));
  }

  @PutMapping("/roles/{id}")
  @PreAuthorize("hasAuthority('system:role:manage') and principal.roleId() == 1")
  public CommonResult<Void> updateRole(
      @PathVariable @Positive long id, @Valid @RequestBody RoleUpdateReqVO req) {
    service.editRole(id, req);
    return CommonResult.ok(null);
  }

  @GetMapping("/permissions")
  @PreAuthorize("hasAuthority('system:role:manage') and principal.roleId() == 1")
  public CommonResult<List<PermissionRespVO>> permissions() {
    return CommonResult.ok(service.permissions());
  }
}
