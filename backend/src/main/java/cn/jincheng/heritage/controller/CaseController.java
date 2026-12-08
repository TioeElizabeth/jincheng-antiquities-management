package cn.jincheng.heritage.controller;

import cn.jincheng.common.ApiResponse;
import cn.jincheng.heritage.controller.vo.BusinessRequests.*;
import cn.jincheng.heritage.service.*;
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
  public ApiResponse<?> list(
      @RequestParam CaseKind kind,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(required = false) String status,
      @RequestParam(defaultValue = "false") boolean mine,
      @RequestParam(required = false) Long directoryId) {
    return ApiResponse.ok(cases.list(kind, page, size, keyword, status, mine, directoryId));
  }

  @GetMapping("/cases/{id}")
  public ApiResponse<?> detail(@PathVariable long id) {
    return ApiResponse.ok(cases.detail(id));
  }

  @PostMapping("/cases")
  public ApiResponse<?> create(@RequestBody @Valid CaseCreate body) {
    return ApiResponse.ok(cases.create(body));
  }

  @PostMapping("/cases/{id}/actions")
  public ApiResponse<?> act(@PathVariable long id, @RequestBody @Valid CaseAction body) {
    return ApiResponse.ok(cases.act(id, body));
  }

  @PostMapping(path = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize("hasAnyAuthority('property:write','hazard:write','resource:write')")
  public ApiResponse<?> upload(@RequestParam MultipartFile file) throws IOException {
    if (file.getSize() > 4L * 1024 * 1024)
      throw new cn.jincheng.common.BizException(400, "单文件上限为 4 MiB");
    return ApiResponse.ok(workspace.upload(file.getOriginalFilename(), file.getBytes()));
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
