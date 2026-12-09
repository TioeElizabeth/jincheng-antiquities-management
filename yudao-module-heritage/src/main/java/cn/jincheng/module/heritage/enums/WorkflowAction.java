package cn.jincheng.module.heritage.enums;

import jakarta.validation.constraints.*;

/** 业务流程使用的枚举值。 */
public enum WorkflowAction {
  APPROVE,
  REJECT,
  RECTIFY,
  RESUBMIT
}
