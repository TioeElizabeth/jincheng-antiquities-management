package cn.jincheng.module.heritage.service.workflow;

import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.module.heritage.controller.admin.workflow.vo.CaseActionReqVO;
import cn.jincheng.module.heritage.controller.admin.workflow.vo.CaseCreateReqVO;
import cn.jincheng.module.heritage.enums.CaseKind;
import java.util.*;

/** 晋城古名居业务单与分级审核服务。 */
public interface CaseService {
  PageResult<Map<String, Object>> list(
      CaseKind kind,
      int page,
      int size,
      String keyword,
      String status,
      boolean mineOnly,
      Long directoryId);

  Map<String, Object> detail(long id);

  Map<String, Object> create(CaseCreateReqVO req);

  Map<String, Object> act(long id, CaseActionReqVO req);

  Map<String, Object> content(long id, boolean download);

  Map<String, Object> evidence(long caseId, long historyId);
}
