package cn.jincheng.heritage.service;

import cn.jincheng.common.BizException;
import cn.jincheng.heritage.controller.vo.BusinessRequests.*;

/** 显式列出合法流转，终态和未列出的组合一律禁止再次审批。 */
public final class CaseTransition {
    private CaseTransition() {}

    public static String next(CaseKind kind, String current, Action action) {
        boolean accept = action == Action.APPROVE;
        if (action == Action.RESUBMIT && current.equals("已退回")) return "待初审";
        if (action == Action.RECTIFY && kind == CaseKind.HAZARD && current.equals("待整改")) return "待验收初审";
        if (action != Action.APPROVE && action != Action.REJECT) throw conflict();
        return switch (kind) {
            case DOWNLOAD, RESOURCE -> {
                if (!current.equals("待审核")) throw conflict();
                yield accept ? (kind == CaseKind.RESOURCE ? "已上架" : "已通过") : "已驳回";
            }
            case PROPERTY, HAZARD -> switch (current) {
                case "待初审" -> accept ? "待复核" : "已退回";
                case "待复核" -> accept ? (kind == CaseKind.HAZARD ? "待整改" : "已生效") : "已退回";
                case "待验收初审" -> {
                    if (kind != CaseKind.HAZARD) throw conflict();
                    yield accept ? "待验收复核" : "待整改";
                }
                case "待验收复核" -> {
                    if (kind != CaseKind.HAZARD) throw conflict();
                    yield accept ? "已闭环" : "待整改";
                }
                default -> throw conflict();
            };
        };
    }

    private static BizException conflict() {
        return new BizException(409, "该记录当前状态不支持此操作，请刷新");
    }
}
