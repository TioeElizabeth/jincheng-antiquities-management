package cn.jincheng.heritage.controller;

import cn.jincheng.common.*;
import cn.jincheng.heritage.controller.vo.BusinessRequests.*;
import cn.jincheng.heritage.service.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "古名物档案与编目")
public class ArchiveController {
  private final ArchiveService archives;
  private final WorkspaceService workspace;

  public ArchiveController(ArchiveService archives, WorkspaceService workspace) {
    this.archives = archives;
    this.workspace = workspace;
  }

  @GetMapping("/archives")
  @PreAuthorize("hasAuthority('archive:read')")
  public ApiResponse<PageResult<Map<String, Object>>> list(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(required = false) Long categoryId,
      @RequestParam(required = false) String level,
      @RequestParam(required = false) String district) {
    return ApiResponse.ok(archives.search(page, size, keyword, categoryId, level, district));
  }

  @GetMapping("/archives/points")
  @PreAuthorize("hasAuthority('archive:read')")
  public ApiResponse<?> points() {
    return ApiResponse.ok(archives.points());
  }

  @GetMapping("/archives/{id}")
  @PreAuthorize("hasAuthority('archive:read')")
  public ApiResponse<?> detail(@PathVariable long id) {
    return ApiResponse.ok(archives.detail(id));
  }

  @PostMapping("/archives")
  @PreAuthorize("hasAuthority('archive:write')")
  public ApiResponse<?> create(@Valid @RequestBody ArchiveSave body) {
    return ApiResponse.ok(archives.save(null, body));
  }

  @PutMapping("/archives/{id}")
  @PreAuthorize("hasAuthority('archive:write')")
  public ApiResponse<?> update(@PathVariable long id, @Valid @RequestBody ArchiveSave body) {
    return ApiResponse.ok(archives.save(id, body));
  }

  @GetMapping("/categories")
  @PreAuthorize("hasAnyAuthority('archive:read','category:manage')")
  public ApiResponse<?> categories() {
    return ApiResponse.ok(workspace.catalogs(false));
  }

  @GetMapping("/directories")
  @PreAuthorize("hasAnyAuthority('resource:read','category:manage')")
  public ApiResponse<?> directories() {
    return ApiResponse.ok(workspace.catalogs(true));
  }

  @PostMapping("/categories")
  @PreAuthorize("hasAuthority('category:manage')")
  public ApiResponse<?> createCategory(@Valid @RequestBody CatalogSave body) {
    return ApiResponse.ok(workspace.saveCatalog(false, null, body));
  }

  @PutMapping("/categories/{id}")
  @PreAuthorize("hasAuthority('category:manage')")
  public ApiResponse<?> updateCategory(
      @PathVariable long id, @Valid @RequestBody CatalogSave body) {
    return ApiResponse.ok(workspace.saveCatalog(false, id, body));
  }

  @PostMapping("/directories")
  @PreAuthorize("hasAuthority('category:manage')")
  public ApiResponse<?> createDirectory(@Valid @RequestBody CatalogSave body) {
    return ApiResponse.ok(workspace.saveCatalog(true, null, body));
  }

  @PutMapping("/directories/{id}")
  @PreAuthorize("hasAuthority('category:manage')")
  public ApiResponse<?> updateDirectory(
      @PathVariable long id, @Valid @RequestBody CatalogSave body) {
    return ApiResponse.ok(workspace.saveCatalog(true, id, body));
  }
}
