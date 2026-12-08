package cn.jincheng.heritage;

import cn.jincheng.common.BizException;
import cn.jincheng.heritage.service.CaseTransition;
import org.junit.jupiter.api.Test;
import static cn.jincheng.heritage.controller.vo.BusinessRequests.Action.*;
import static cn.jincheng.heritage.controller.vo.BusinessRequests.CaseKind.*;
import static org.junit.jupiter.api.Assertions.*;

class CaseTransitionTest {
    @Test void hazardRequiresBothReviewsAndBothAcceptanceSteps() {
        String progress = CaseTransition.next(HAZARD, "待初审", APPROVE);
        assertEquals("待复核",progress);
        progress = CaseTransition.next(HAZARD,progress,APPROVE);
        assertEquals("待整改",progress);
        progress = CaseTransition.next(HAZARD,progress,RECTIFY);
        assertEquals("待验收初审",progress);
        progress = CaseTransition.next(HAZARD,progress,APPROVE);
        assertEquals("待验收复核",progress);
        assertEquals("已闭环",CaseTransition.next(HAZARD,progress,APPROVE));
        assertEquals("待整改",CaseTransition.next(HAZARD,progress,REJECT));
    }
    @Test void returnedApplicationsCanBeResubmittedOnlyAfterRejection() {
        assertEquals("已退回",CaseTransition.next(PROPERTY,"待复核",REJECT));
        assertEquals("待初审",CaseTransition.next(PROPERTY,"已退回",RESUBMIT));
        assertThrows(BizException.class, () -> CaseTransition.next(PROPERTY,"待复核",RESUBMIT));
    }
    @Test void publishedResourceCannotBeApprovedAgain() {
        assertEquals("已上架",CaseTransition.next(RESOURCE,"待审核",APPROVE));
        assertThrows(BizException.class, () -> CaseTransition.next(RESOURCE,"已上架",APPROVE));
        assertThrows(BizException.class, () -> CaseTransition.next(DOWNLOAD,"已通过",REJECT));
    }
}
