package cn.jincheng.module.heritage.controller.admin.report;

import cn.jincheng.framework.common.audit.AuditRecorder;
import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.module.heritage.enums.CaseKind;
import cn.jincheng.module.heritage.service.archive.ArchiveService;
import cn.jincheng.module.heritage.service.workflow.CaseService;
import cn.jincheng.module.heritage.service.workspace.WorkspaceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import org.springframework.http.ContentDisposition;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** 分页读取同一数据库快照。导出沿用列表的记录可见范围与筛选条件。 */
@RestController
@RequestMapping("/api/exports")
@Tag(name = "台账导出")
@Transactional(isolation = Isolation.REPEATABLE_READ, rollbackFor = IOException.class)
public class RegisterExportController {
  private final ArchiveService archives;
  private final CaseService cases;
  private final WorkspaceService workspace;
  private final AuditRecorder audit;

  public RegisterExportController(
      ArchiveService archives, CaseService cases, WorkspaceService workspace, AuditRecorder audit) {
    this.archives = archives;
    this.cases = cases;
    this.workspace = workspace;
    this.audit = audit;
  }

  @GetMapping(value = "/archives", produces = "text/csv")
  @PreAuthorize("hasAuthority('archive:read')")
  public void archives(
      HttpServletResponse response,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(required = false) Long categoryId,
      @RequestParam(defaultValue = "") String level,
      @RequestParam(defaultValue = "") String district,
      @RequestParam(defaultValue = "property") String scope)
      throws IOException {
    write(
        response,
        "archive".equals(scope) ? "档案" : "产权台账",
        List.of("档案编号", "名称", "分类", "区县", "位置", "保护级别", "产权单位", "产权性质", "权属状态", "面积（㎡）"),
        row ->
            java.util.Arrays.asList(
                row.code(),
                row.name(),
                row.categoryName(),
                row.district(),
                row.location(),
                row.level(),
                row.ownerUnit(),
                row.ownership(),
                row.ownershipStatus(),
                row.area()),
        page -> archives.search(page, 100, keyword, categoryId, level, district));
  }

  @GetMapping(value = "/hazards", produces = "text/csv")
  @PreAuthorize("hasAuthority('workflow:read')")
  public void hazards(
      HttpServletResponse response,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(defaultValue = "") String status)
      throws IOException {
    write(
        response,
        "隐患台账",
        List.of("事项", "档案", "部位", "类型", "等级", "状态", "上报人", "上报时间"),
        List.of(
            "title",
            "archiveName",
            "part",
            "category",
            "severity",
            "status",
            "creatorName",
            "createdAt"),
        page -> cases.list(CaseKind.HAZARD, page, 100, keyword, status, false, null));
  }

  @GetMapping(value = "/guardians", produces = "text/csv")
  @PreAuthorize("hasAuthority('organization:read')")
  public void guardians(
      HttpServletResponse response,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(defaultValue = "") String district,
      @RequestParam(defaultValue = "") String unit)
      throws IOException {
    write(
        response,
        "文保员名册",
        List.of("姓名", "区县", "单位", "责任点位", "电话"),
        List.of("name", "district", "unit", "site", "phone"),
        page -> workspace.guardians(page, 100, keyword, district, unit));
  }

  private void write(
      HttpServletResponse response,
      String title,
      List<String> labels,
      List<String> keys,
      IntFunction<PageResult<Map<String, Object>>> fetchPage)
      throws IOException {
    write(response, title, labels, row -> keys.stream().map(row::get).toList(), fetchPage);
  }

  private <T> void write(
      HttpServletResponse response,
      String title,
      List<String> labels,
      java.util.function.Function<T, List<?>> columns,
      IntFunction<PageResult<T>> fetchPage)
      throws IOException {
    PageResult<T> result = fetchPage.apply(1);
    response.setContentType("text/csv;charset=UTF-8");
    response.setHeader("Cache-Control", "no-store");
    response.setHeader(
        "Content-Disposition",
        ContentDisposition.attachment()
            .filename(title + ".csv", StandardCharsets.UTF_8)
            .build()
            .toString());
    var writer =
        new java.io.BufferedWriter(
            new java.io.OutputStreamWriter(response.getOutputStream(), StandardCharsets.UTF_8));
    writer.write('\ufeff');
    writer.write(String.join(",", labels));
    writer.write("\r\n");
    long count = 0;
    int page = 1;
    while (!result.list().isEmpty()) {
      for (var row : result.list()) {
        var values = columns.apply(row);
        for (int column = 0; column < values.size(); column++) {
          if (column > 0) writer.write(',');
          writer.write(csvCell(values.get(column)));
        }
        writer.write("\r\n");
      }
      count += result.list().size();
      if (count >= result.total()) break;
      result = fetchPage.apply(++page);
    }
    writer.flush();
    audit.record("导出" + title, "共 " + count + " 条");
  }

  /** CSV 中转义双引号，同时阻止台账文本被表格软件当作公式执行。 */
  private static String csvCell(Object value) {
    String text = value == null ? "" : value.toString();
    String trimmed = text.stripLeading();
    if (value instanceof String && !trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
      text = "'" + text;
    return "\"" + text.replace("\"", "\"\"") + "\"";
  }
}
