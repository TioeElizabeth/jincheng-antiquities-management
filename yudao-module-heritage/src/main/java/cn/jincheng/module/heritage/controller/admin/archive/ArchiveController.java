package cn.jincheng.module.heritage.controller.admin.archive;

import cn.jincheng.framework.common.pojo.CommonResult;
import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.module.heritage.controller.admin.archive.vo.*;
import cn.jincheng.module.heritage.controller.admin.archive.vo.ArchiveSaveReqVO;
import cn.jincheng.module.heritage.controller.admin.archive.vo.CatalogSaveReqVO;
import cn.jincheng.module.heritage.service.archive.ArchiveService;
import cn.jincheng.module.heritage.service.workspace.WorkspaceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "古名居档案与编目")
public class ArchiveController {
  private final ArchiveService archives;
  private final WorkspaceService workspace;

  public ArchiveController(ArchiveService archives, WorkspaceService workspace) {
    this.archives = archives;
    this.workspace = workspace;
  }

  @GetMapping({"/properties", "/archives"})
  @PreAuthorize("hasAuthority('archive:read')")
  public CommonResult<PageResult<ArchiveRespVO>> list(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(required = false) Long categoryId,
      @RequestParam(required = false) String level,
      @RequestParam(required = false) String district) {
    return CommonResult.ok(archives.search(page, size, keyword, categoryId, level, district));
  }

  @GetMapping({"/properties/points", "/archives/points"})
  @PreAuthorize("hasAuthority('archive:read')")
  public CommonResult<List<ArchivePointRespVO>> points() {
    return CommonResult.ok(archives.points());
  }

  @GetMapping({"/properties/next-code", "/archives/next-code"})
  @PreAuthorize("hasAuthority('archive:write')")
  public CommonResult<String> nextCode() {
    return CommonResult.ok(archives.nextCode());
  }

  @GetMapping({"/properties/{id}", "/archives/{id}"})
  @PreAuthorize("hasAuthority('archive:read')")
  public CommonResult<ArchiveRespVO> detail(@PathVariable long id) {
    return CommonResult.ok(archives.detail(id));
  }

  @PostMapping({"/properties", "/archives"})
  @PreAuthorize("hasAuthority('archive:write')")
  public CommonResult<?> create(@Valid @RequestBody ArchiveSaveReqVO body) {
    return CommonResult.ok(archives.save(null, body));
  }

  @PutMapping({"/properties/{id}", "/archives/{id}"})
  @PreAuthorize("hasAuthority('archive:write')")
  public CommonResult<?> update(@PathVariable long id, @Valid @RequestBody ArchiveSaveReqVO body) {
    return CommonResult.ok(archives.save(id, body));
  }

  @GetMapping("/categories")
  @PreAuthorize("hasAnyAuthority('archive:read','category:manage')")
  public CommonResult<?> categories() {
    return CommonResult.ok(workspace.catalogs(false));
  }

  @GetMapping("/directories")
  @PreAuthorize("hasAnyAuthority('resource:read','category:manage')")
  public CommonResult<?> directories() {
    return CommonResult.ok(workspace.catalogs(true));
  }

  @PostMapping("/categories")
  @PreAuthorize("hasAuthority('category:manage')")
  public CommonResult<?> createCategory(@Valid @RequestBody CatalogSaveReqVO body) {
    return CommonResult.ok(workspace.saveCatalog(false, null, body));
  }

  @PutMapping("/categories/{id}")
  @PreAuthorize("hasAuthority('category:manage')")
  public CommonResult<?> updateCategory(
      @PathVariable long id, @Valid @RequestBody CatalogSaveReqVO body) {
    return CommonResult.ok(workspace.saveCatalog(false, id, body));
  }

  @PostMapping("/directories")
  @PreAuthorize("hasAuthority('category:manage')")
  public CommonResult<?> createDirectory(@Valid @RequestBody CatalogSaveReqVO body) {
    return CommonResult.ok(workspace.saveCatalog(true, null, body));
  }

  @PutMapping("/directories/{id}")
  @PreAuthorize("hasAuthority('category:manage')")
  public CommonResult<?> updateDirectory(
      @PathVariable long id, @Valid @RequestBody CatalogSaveReqVO body) {
    return CommonResult.ok(workspace.saveCatalog(true, id, body));
  }
}
