package cn.jincheng.heritage.controller;

import cn.jincheng.common.ApiResponse;
import cn.jincheng.heritage.controller.vo.BusinessRequests.GuardianSave;
import cn.jincheng.heritage.service.WorkspaceService;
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
  public ApiResponse<?> dashboard() {
    return ApiResponse.ok(workspace.dashboard());
  }

  @GetMapping("/messages")
  @PreAuthorize("hasAuthority('dashboard:read')")
  public ApiResponse<?> messages(
      @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
    return ApiResponse.ok(workspace.messages(page, size));
  }

  @PostMapping("/messages/{id}/read")
  @PreAuthorize("hasAuthority('dashboard:read')")
  public ApiResponse<?> read(@PathVariable long id) {
    workspace.read(id);
    return ApiResponse.ok(true);
  }

  @PostMapping("/messages/read-all")
  @PreAuthorize("hasAuthority('dashboard:read')")
  public ApiResponse<?> readAll() {
    workspace.read(null);
    return ApiResponse.ok(true);
  }

  @GetMapping("/guardians")
  @PreAuthorize("hasAuthority('organization:read')")
  public ApiResponse<?> guardians(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(defaultValue = "") String district,
      @RequestParam(defaultValue = "") String unit) {
    return ApiResponse.ok(workspace.guardians(page, size, keyword, district, unit));
  }

  @GetMapping("/organization")
  @PreAuthorize("hasAuthority('organization:read')")
  public ApiResponse<?> organization() {
    return ApiResponse.ok(workspace.organization());
  }

  @PostMapping("/guardians")
  @PreAuthorize("hasAuthority('organization:manage')")
  public ApiResponse<?> createGuardian(@RequestBody @Valid GuardianSave body) {
    return ApiResponse.ok(workspace.guardian(null, body));
  }

  @PutMapping("/guardians/{id}")
  @PreAuthorize("hasAuthority('organization:manage')")
  public ApiResponse<?> updateGuardian(
      @PathVariable long id, @RequestBody @Valid GuardianSave body) {
    return ApiResponse.ok(workspace.guardian(id, body));
  }

  @DeleteMapping("/guardians/{id}")
  @PreAuthorize("hasAuthority('organization:manage')")
  public ApiResponse<?> removeGuardian(@PathVariable long id) {
    workspace.removeGuardian(id);
    return ApiResponse.ok(true);
  }
}
