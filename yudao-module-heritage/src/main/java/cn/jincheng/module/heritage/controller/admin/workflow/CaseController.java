package cn.jincheng.module.heritage.controller.admin.workflow;

import cn.jincheng.framework.common.exception.ServiceException;
import cn.jincheng.framework.common.pojo.CommonResult;
import cn.jincheng.module.heritage.controller.admin.workflow.vo.CaseActionReqVO;
import cn.jincheng.module.heritage.controller.admin.workflow.vo.CaseCreateReqVO;
import cn.jincheng.module.heritage.enums.CaseKind;
import cn.jincheng.module.heritage.service.workflow.CaseService;
import cn.jincheng.module.heritage.service.workspace.WorkspaceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@Tag(name = "产权、隐患与数字资源工作流")
public class CaseController {
  private final CaseService cases;
  private final WorkspaceService workspace;

  public CaseController(CaseService cases, WorkspaceService workspace) {
    this.cases = cases;
    this.workspace = workspace;
  }

  @GetMapping("/cases")
  public CommonResult<?> list(
      @RequestParam CaseKind kind,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(required = false) String status,
      @RequestParam(defaultValue = "false") boolean mine,
      @RequestParam(required = false) Long directoryId) {
    return CommonResult.ok(cases.list(kind, page, size, keyword, status, mine, directoryId));
  }

  @GetMapping("/cases/{id}")
  public CommonResult<?> detail(@PathVariable long id) {
    return CommonResult.ok(cases.detail(id));
  }

  @PostMapping("/cases")
  public CommonResult<?> create(@RequestBody @Valid CaseCreateReqVO body) {
    return CommonResult.ok(cases.create(body));
  }

  @PostMapping("/cases/{id}/actions")
  public CommonResult<?> act(@PathVariable long id, @RequestBody @Valid CaseActionReqVO body) {
    return CommonResult.ok(cases.act(id, body));
  }

  @PostMapping(path = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize("hasAnyAuthority('property:write','hazard:write','resource:write')")
  public CommonResult<?> upload(@RequestParam MultipartFile file) throws IOException {
    if (file.getSize() > 4L * 1024 * 1024) throw new ServiceException(400, "单文件上限为 4 MiB");
    return CommonResult.ok(workspace.upload(file.getOriginalFilename(), file.getBytes()));
  }

  private ResponseEntity<byte[]> binary(Map<String, Object> file) {
    ContentDisposition name =
        ContentDisposition.attachment()
            .filename((String) file.get("name"), StandardCharsets.UTF_8)
            .build();
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, name.toString())
        .cacheControl(CacheControl.noStore())
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .body((byte[]) file.get("content"));
  }

  @GetMapping("/cases/{id}/attachment")
  public ResponseEntity<byte[]> attachment(@PathVariable long id) {
    return binary(cases.content(id, false));
  }

  @GetMapping("/cases/{id}/download")
  public ResponseEntity<byte[]> download(@PathVariable long id) {
    return binary(cases.content(id, true));
  }

  @GetMapping("/cases/{id}/history/{eventId}/attachment")
  public ResponseEntity<byte[]> evidence(@PathVariable long id, @PathVariable long eventId) {
    return binary(cases.evidence(id, eventId));
  }
}
