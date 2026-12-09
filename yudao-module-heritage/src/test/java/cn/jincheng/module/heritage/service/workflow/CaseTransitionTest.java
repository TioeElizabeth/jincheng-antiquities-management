package cn.jincheng.module.heritage.service.workflow;

import static cn.jincheng.module.heritage.enums.CaseKind.*;
import static cn.jincheng.module.heritage.enums.WorkflowAction.*;
import static org.junit.jupiter.api.Assertions.*;

import cn.jincheng.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

class CaseTransitionTest {
  @Test
  void hazardRequiresBothReviewsAndBothAcceptanceSteps() {
    String progress = CaseTransition.next(HAZARD, "待初审", APPROVE);
    assertEquals("待复核", progress);
    progress = CaseTransition.next(HAZARD, progress, APPROVE);
    assertEquals("待整改填报", progress);
    progress = CaseTransition.next(HAZARD, progress, RECTIFY);
    assertEquals("待验收初审", progress);
    progress = CaseTransition.next(HAZARD, progress, APPROVE);
    assertEquals("待验收复核", progress);
    assertEquals("已闭环", CaseTransition.next(HAZARD, progress, APPROVE));
    assertEquals("待整改填报", CaseTransition.next(HAZARD, progress, REJECT));
  }

  @Test
  void returnedApplicationsCanBeResubmittedOnlyAfterRejection() {
    assertEquals("已退回", CaseTransition.next(PROPERTY, "待复核", REJECT));
    assertEquals("待初审", CaseTransition.next(PROPERTY, "已退回", RESUBMIT));
    assertThrows(ServiceException.class, () -> CaseTransition.next(PROPERTY, "待复核", RESUBMIT));
  }

  @Test
  void publishedResourceCannotBeApprovedAgain() {
    assertEquals("已上架", CaseTransition.next(RESOURCE, "待审核", APPROVE));
    assertThrows(ServiceException.class, () -> CaseTransition.next(RESOURCE, "已上架", APPROVE));
    assertThrows(ServiceException.class, () -> CaseTransition.next(DOWNLOAD, "已通过", REJECT));
  }
}
