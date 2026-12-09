package cn.jincheng.module.heritage.controller.admin.workspace;

import cn.jincheng.framework.common.pojo.CommonResult;
import cn.jincheng.module.heritage.controller.admin.workspace.vo.GuardianSaveReqVO;
import cn.jincheng.module.heritage.service.workspace.WorkspaceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "工作台、消息与组织架构")
public class WorkspaceController {
  private final WorkspaceService workspace;

  public WorkspaceController(WorkspaceService workspace) {
    this.workspace = workspace;
  }

  @GetMapping("/dashboard")
  @PreAuthorize("hasAuthority('dashboard:read')")
  public CommonResult<?> dashboard() {
    return CommonResult.ok(workspace.dashboard());
  }

  @GetMapping("/messages")
  @PreAuthorize("hasAuthority('dashboard:read')")
  public CommonResult<?> messages(
      @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
    return CommonResult.ok(workspace.messages(page, size));
  }

  @PostMapping("/messages/{id}/read")
  @PreAuthorize("hasAuthority('dashboard:read')")
  public CommonResult<?> read(@PathVariable long id) {
    workspace.read(id);
    return CommonResult.ok(true);
  }

  @PostMapping("/messages/read-all")
  @PreAuthorize("hasAuthority('dashboard:read')")
  public CommonResult<?> readAll() {
    workspace.read(null);
    return CommonResult.ok(true);
  }

  @GetMapping("/guardians")
  @PreAuthorize("hasAuthority('organization:read')")
  public CommonResult<?> guardians(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(defaultValue = "") String district,
      @RequestParam(defaultValue = "") String unit) {
    return CommonResult.ok(workspace.guardians(page, size, keyword, district, unit));
  }

  @GetMapping("/organization")
  @PreAuthorize("hasAuthority('organization:read')")
  public CommonResult<?> organization() {
    return CommonResult.ok(workspace.organization());
  }

  @PostMapping("/guardians")
  @PreAuthorize("hasAuthority('organization:manage')")
  public CommonResult<?> createGuardian(@RequestBody @Valid GuardianSaveReqVO body) {
    return CommonResult.ok(workspace.guardian(null, body));
  }

  @PutMapping("/guardians/{id}")
  @PreAuthorize("hasAuthority('organization:manage')")
  public CommonResult<?> updateGuardian(
      @PathVariable long id, @RequestBody @Valid GuardianSaveReqVO body) {
    return CommonResult.ok(workspace.guardian(id, body));
  }

  @DeleteMapping("/guardians/{id}")
  @PreAuthorize("hasAuthority('organization:manage')")
  public CommonResult<?> removeGuardian(@PathVariable long id) {
    workspace.removeGuardian(id);
    return CommonResult.ok(true);
  }
}
