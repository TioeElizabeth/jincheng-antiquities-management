package cn.jincheng.framework.web.core.handler;

import cn.jincheng.framework.common.audit.AuditRecorder;
import cn.jincheng.framework.common.exception.ServiceException;
import cn.jincheng.framework.common.pojo.CommonResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** 统一翻译业务异常，数据库结构和异常堆栈仅供服务端诊断。 */
@RestControllerAdvice
public class GlobalExceptionHandler {
  private final AuditRecorder audit;

  public GlobalExceptionHandler(AuditRecorder audit) {
    this.audit = audit;
  }

  @ExceptionHandler(ServiceException.class)
  public ResponseEntity<?> business(ServiceException ex, HttpServletRequest req) {
    if (ex.status() == 403) denied(req);
    return error(ex.status(), ex.getMessage());
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<?> forbidden(HttpServletRequest req) {
    denied(req);
    return error(403, "无权执行此操作");
  }

  @ExceptionHandler({
    MethodArgumentNotValidException.class,
    ConstraintViolationException.class,
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class,
    MissingServletRequestParameterException.class
  })
  public ResponseEntity<?> invalid() {
    return error(400, "请求参数无效，请检查必填字段、长度及取值范围");
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<?> tooLarge() {
    return error(413, "文件超过允许大小");
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<?> conflict() {
    return error(409, "数据重复或引用关系冲突");
  }

  @ExceptionHandler({
    DataAccessResourceFailureException.class,
    QueryTimeoutException.class,
    UncategorizedDataAccessException.class
  })
  public ResponseEntity<?> unavailable() {
    return error(503, "存储服务暂不可用");
  }

  private void denied(HttpServletRequest req) {
    audit.record("权限拒绝", req.getMethod() + " " + req.getRequestURI());
  }

  private ResponseEntity<?> error(int status, String message) {
    return ResponseEntity.status(status).body(CommonResult.error(status, message));
  }
}
