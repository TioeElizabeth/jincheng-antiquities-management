package cn.jincheng.module.heritage.service.workflow;

import cn.jincheng.framework.common.exception.ServiceException;
import cn.jincheng.module.heritage.enums.CaseKind;
import cn.jincheng.module.heritage.enums.WorkflowAction;

/** 显式列出合法流转，终态和未列出的组合一律禁止再次审批。 */
public final class CaseTransition {
  private CaseTransition() {}

  public static String next(CaseKind kind, String current, WorkflowAction action) {
    boolean accept = action == WorkflowAction.APPROVE;
    if (action == WorkflowAction.RESUBMIT && current.equals("已退回")) return "待初审";
    if (action == WorkflowAction.RECTIFY && kind == CaseKind.HAZARD && current.equals("待整改填报"))
      return "待验收初审";
    if (action != WorkflowAction.APPROVE && action != WorkflowAction.REJECT) throw conflict();
    return switch (kind) {
      case DOWNLOAD, RESOURCE -> {
        if (!current.equals("待审核")) throw conflict();
        yield accept ? (kind == CaseKind.RESOURCE ? "已上架" : "已通过") : "已驳回";
      }
      case PROPERTY, HAZARD ->
          switch (current) {
            case "待初审" -> accept ? "待复核" : "已退回";
            case "待复核" -> accept ? (kind == CaseKind.HAZARD ? "待整改填报" : "已生效") : "已退回";
            case "待验收初审" -> {
              if (kind != CaseKind.HAZARD) throw conflict();
              yield accept ? "待验收复核" : "待整改填报";
            }
            case "待验收复核" -> {
              if (kind != CaseKind.HAZARD) throw conflict();
              yield accept ? "已闭环" : "待整改填报";
            }
            default -> throw conflict();
          };
    };
  }

  private static ServiceException conflict() {
    return new ServiceException(409, "该记录当前状态不支持此操作，请刷新");
  }
}
