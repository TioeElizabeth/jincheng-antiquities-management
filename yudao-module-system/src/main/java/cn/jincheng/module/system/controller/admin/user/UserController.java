package cn.jincheng.module.system.controller.admin.user;

import cn.jincheng.framework.common.pojo.CommonResult;
import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.module.system.controller.admin.user.vo.UserCreateReqVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserPageItemRespVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserResetPasswordReqVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserUpdateReqVO;
import cn.jincheng.module.system.service.user.AdminUserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** 用户管理管理接口，独立校验管理权限。 */
@Tag(name = "用户管理")
@RestController
@Validated
@RequestMapping("/api/system")
public class UserController {
  private final AdminUserService service;

  public UserController(AdminUserService service) {
    this.service = service;
  }

  @GetMapping("/users")
  @PreAuthorize("hasAuthority('system:user:manage') and principal.roleId() == 1")
  public CommonResult<PageResult<UserPageItemRespVO>> users(
      @RequestParam(defaultValue = "") @Size(max = 100) String keyword,
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return CommonResult.ok(service.users(keyword, page, size));
  }

  @PostMapping("/users")
  @PreAuthorize("hasAuthority('system:user:manage') and principal.roleId() == 1")
  public CommonResult<Long> createUser(@Valid @RequestBody UserCreateReqVO req) {
    return CommonResult.ok(service.createUser(req));
  }

  @PutMapping("/users/{id}")
  @PreAuthorize("hasAuthority('system:user:manage') and principal.roleId() == 1")
  public CommonResult<Void> updateUser(
      @PathVariable @Positive long id, @Valid @RequestBody UserUpdateReqVO req) {
    service.editUser(id, req);
    return CommonResult.ok(null);
  }

  @PutMapping("/users/{id}/password")
  @PreAuthorize("hasAuthority('system:user:manage') and principal.roleId() == 1")
  public CommonResult<Void> resetPassword(
      @PathVariable @Positive long id, @Valid @RequestBody UserResetPasswordReqVO req) {
    service.reset(id, req.newPassword());
    return CommonResult.ok(null);
  }
}
