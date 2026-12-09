package cn.jincheng.module.system.service.logger;

import cn.jincheng.framework.common.audit.AuditRecorder;
import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.framework.security.core.CurrentUser;
import cn.jincheng.module.system.controller.admin.logger.vo.OperateLogRespVO;
import cn.jincheng.module.system.dal.mysql.permission.SystemAccessMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 写入关键事件。业务写入和相应成功审计共享调用方事务。 */
@Service
public class OperateLogService implements AuditRecorder {
  private final SystemAccessMapper mapper;

  public OperateLogService(SystemAccessMapper mapper) {
    this.mapper = mapper;
  }

  public void record(String action, String target) {
    recordAs(CurrentUser.username(), action, target);
  }

  public void recordAs(String username, String action, String target) {
    mapper.audit(username, action, target.substring(0, Math.min(255, target.length())));
  }

  @Transactional(readOnly = true)
  public PageResult<OperateLogRespVO> audits(String keyword, int page, int size) {
    return new PageResult<>(
        mapper.audits(keyword, (long) (page - 1) * size, size), mapper.countAudit(keyword));
  }
}
