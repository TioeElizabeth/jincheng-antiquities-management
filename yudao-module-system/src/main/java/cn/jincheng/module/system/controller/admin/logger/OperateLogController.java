package cn.jincheng.module.system.controller.admin.logger;

import cn.jincheng.framework.common.pojo.CommonResult;
import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.module.system.controller.admin.logger.vo.OperateLogRespVO;
import cn.jincheng.module.system.service.logger.OperateLogService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** 操作日志管理接口，独立校验管理权限。 */
@Tag(name = "操作日志")
@RestController
@Validated
@RequestMapping("/api/system")
public class OperateLogController {
  private final OperateLogService service;

  public OperateLogController(OperateLogService service) {
    this.service = service;
  }

  @GetMapping("/audits")
  @PreAuthorize("hasAuthority('system:audit:read')")
  public CommonResult<PageResult<OperateLogRespVO>> audits(
      @RequestParam(defaultValue = "") @Size(max = 100) String keyword,
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return CommonResult.ok(service.audits(keyword, page, size));
  }
}
