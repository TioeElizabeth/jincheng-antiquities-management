package cn.jincheng.module.heritage.service.workflow;

import static cn.jincheng.module.heritage.util.RequestText.text;

import cn.jincheng.framework.common.audit.AuditRecorder;
import cn.jincheng.framework.common.exception.ServiceException;
import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.framework.security.core.CurrentUser;
import cn.jincheng.module.heritage.controller.admin.workflow.vo.CaseActionReqVO;
import cn.jincheng.module.heritage.controller.admin.workflow.vo.CaseCreateReqVO;
import cn.jincheng.module.heritage.dal.mysql.HeritageRepository;
import cn.jincheng.module.heritage.enums.CaseKind;
import cn.jincheng.module.heritage.enums.WorkflowAction;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 权属、隐患、资源与下载申请共用流程记录；每个类别有独立的写入校验和状态转换。 */
@Service
public class CaseServiceImpl implements CaseService {
  private static final String FIELDS =
      "c.*,a.name archive_name,a.level archive_level,u.display_name creator_name,"
          + "d.name directory_name,f.name file_name,f.size file_size,r.title resource_name";
  private static final String FROM =
      " FROM heritage_case c LEFT JOIN heritage_archive a ON a.id=c.archive_id JOIN sys_user u ON"
          + " u.id=c.creator_id LEFT JOIN heritage_directory d ON d.id=c.directory_id LEFT JOIN"
          + " heritage_file f ON f.id=c.file_id LEFT JOIN heritage_case r ON r.id=c.resource_id ";
  private final HeritageRepository db;
  private final AuditRecorder audit;

  public CaseServiceImpl(HeritageRepository db, AuditRecorder audit) {
    this.db = db;
    this.audit = audit;
  }

  static boolean digital(CaseKind kind) {
    return kind == CaseKind.RESOURCE || kind == CaseKind.DOWNLOAD;
  }

  /** 原型中四类业务分别由文保员、文化站站长和两级文物科发起或审核。 */
  static String readPermission(CaseKind kind) {
    return digital(kind) ? "resource:read" : "workflow:read";
  }

  static String writePermission(CaseKind kind) {
    return switch (kind) {
      case PROPERTY -> "property:write";
      case HAZARD -> "hazard:write";
      case RESOURCE -> "resource:write";
      case DOWNLOAD -> "resource:apply";
    };
  }

  static boolean canReview(CaseKind kind) {
    return CurrentUser.has(digital(kind) ? "resource:review" : "workflow:review");
  }

  static void require(String permission) {
    if (!CurrentUser.has(permission)) throw new ServiceException(403, "当前账号缺少该操作权限");
  }

  static long number(Map<String, Object> row, String key) {
    return ((Number) row.get(key)).longValue();
  }

  static boolean mine(Map<String, Object> row) {
    return number(row, "creatorId") == CurrentUser.id();
  }

  private static final Set<String> PENDING_REVIEW = Set.of("待审核", "待初审", "待复核", "待验收初审", "待验收复核");

  /** 国保、省保由市局复核，其余级别由县局复核。 */
  private static String reviewPermission(CaseKind kind, String status, String level) {
    if (digital(kind)) return "resource:review";
    if (!status.contains("复核")) return "workflow:review:first";
    return Set.of("国保", "省保", "国家级", "省级").contains(text(level))
        ? "workflow:review:final:city"
        : "workflow:review:final:county";
  }

  private static String reviewerLabel(String permission) {
    return switch (permission) {
      case "workflow:review:first" -> "文化站站长";
      case "workflow:review:final:city" -> "市文物局文物科复核人";
      case "workflow:review:final:county" -> "县文物局管理科复核人";
      default -> "资源审核人";
    };
  }

  private String lockedArchiveLevel(CaseKind kind, String status, Long archiveId) {
    if (digital(kind) || !status.contains("复核")) return "";
    return (String)
        db.one("SELECT level FROM heritage_archive WHERE id=? FOR SHARE", archiveId).get("level");
  }

  /** 详情、列表与写入共用审核边界，写入时仍须在锁内重新检查。 */
  private static String reviewBlock(
      CaseKind kind, Map<String, Object> row, String status, String permission) {
    String reviewer = reviewerLabel(permission);
    // V1 固定内置管理员角色 ID，普通审核角色即使具备相同权限也不能自审。
    boolean adminDownload = kind == CaseKind.DOWNLOAD && CurrentUser.get().roleId() == 1L;
    if (mine(row) && !adminDownload) return "本人提交的事项须由另一名具备权限的" + reviewer + "处理。";
    if (status.contains("复核")
        && row.get("lastReviewerId") != null
        && number(row, "lastReviewerId") == CurrentUser.id()) return "复核须由另一名审核人完成。";
    if (!canReview(kind) || !CurrentUser.has(permission)) return "等待" + reviewer + "处理。";
    return "";
  }

  private static void addAvailableActions(CaseKind kind, Map<String, Object> row) {
    String status = (String) row.get("status");
    List<WorkflowAction> actions = List.of();
    if (PENDING_REVIEW.contains(status)) {
      String permission = reviewPermission(kind, status, (String) row.get("archiveLevel"));
      String blocked = reviewBlock(kind, row, status, permission);
      if (blocked.isEmpty()) actions = List.of(WorkflowAction.APPROVE, WorkflowAction.REJECT);
      else row.put("reviewNotice", blocked);
    } else if (mine(row) && CurrentUser.has(writePermission(kind))) {
      if ("待整改填报".equals(status)) actions = List.of(WorkflowAction.RECTIFY);
      if ("已退回".equals(status)) actions = List.of(WorkflowAction.RESUBMIT);
    }
    row.put("availableActions", actions);
  }

  private static boolean shared(String status) {
    return Set.of("已上架", "已生效", "已闭环").contains(status);
  }

  public PageResult<Map<String, Object>> list(
      CaseKind kind,
      int page,
      int size,
      String keyword,
      String status,
      boolean mineOnly,
      Long directoryId) {
    require(readPermission(kind));
    String from = FROM + "WHERE c.kind=? AND (c.title LIKE ? OR a.name LIKE ?)";
    String pattern = "%" + text(keyword) + "%";
    List<Object> args = new ArrayList<>(List.of(kind.name(), pattern, pattern));
    if (mineOnly) {
      from += " AND c.creator_id=?";
      args.add(CurrentUser.id());
    } else if (!canReview(kind)) {
      from += " AND (c.creator_id=? OR c.status IN ('已上架','已生效','已闭环'))";
      args.add(CurrentUser.id());
    }
    if (!text(status).isEmpty()) {
      List<String> statuses =
          Arrays.stream(status.split(",")).map(String::trim).distinct().toList();
      if (statuses.isEmpty() || statuses.size() > 16) throw new ServiceException(400, "状态筛选无效");
      from +=
          " AND c.status IN (" + String.join(",", Collections.nCopies(statuses.size(), "?")) + ")";
      args.addAll(statuses);
    }
    if (directoryId != null) {
      from += " AND c.directory_id=?";
      args.add(directoryId);
    }
    var result = db.page(FIELDS, from, "c.updated_at DESC,c.id DESC", args, page, size);
    result.list().forEach(row -> addAvailableActions(kind, row));
    return result;
  }

  private Map<String, Object> get(long id) {
    return db.one("SELECT " + FIELDS + FROM + "WHERE c.id=?", id);
  }

  public Map<String, Object> detail(long id) {
    Map<String, Object> row = get(id);
    CaseKind kind = CaseKind.valueOf((String) row.get("kind"));
    require(readPermission(kind));
    if (!mine(row) && !shared((String) row.get("status")) && !canReview(kind))
      throw new ServiceException(403, "此业务单仅申请人或审核人可见");
    addAvailableActions(kind, row);
    // 已公开事项仍可展示经办人头像和姓名；联系电话仅向提交人、相关审核人和经办人本人提供。
    row.put(
        "history",
        db.list(
            "SELECT h.id,h.action,h.note,h.result_text,h.file_id,h.created_at,u.display_name"
                + " actor_name, u.avatar actor_avatar, CASE WHEN ? OR h.actor_id=? THEN u.phone"
                + " ELSE NULL END actor_phone FROM heritage_history h JOIN sys_user u ON"
                + " u.id=h.actor_id WHERE h.case_id=? ORDER BY h.id",
            mine(row) || canReview(kind),
            CurrentUser.id(),
            id));
    if (kind == CaseKind.RESOURCE) {
      // 管理人员与提交人核对使用记录，其他账号仅能看到自己的下载历史。
      String downloads =
          "SELECT h.created_at,u.display_name actor_name FROM heritage_history h"
              + " JOIN heritage_case g ON g.id=h.case_id JOIN sys_user u ON u.id=h.actor_id"
              + " WHERE g.resource_id=? AND h.action='下载'";
      row.put(
          "downloads",
          mine(row) || CurrentUser.has("resource:review")
              ? db.list(downloads + " ORDER BY h.id DESC LIMIT 100", id)
              : db.list(
                  downloads + " AND h.actor_id=? ORDER BY h.id DESC LIMIT 100",
                  id,
                  CurrentUser.id()));
    }
    return row;
  }

  private void attach(Long fileId) {
    if (fileId == null) return;
    Map<String, Object> file =
        db.one("SELECT creator_id FROM heritage_file WHERE id=? FOR UPDATE", fileId);
    if (!mine(file)) throw new ServiceException(403, "只能挂接本人上传的附件");
    if (db.count(
            "SELECT EXISTS(SELECT id FROM heritage_case WHERE file_id=?) OR "
                + "EXISTS(SELECT id FROM heritage_history WHERE file_id=?)",
            fileId,
            fileId)
        != 0) throw new ServiceException(409, "此文件已挂接，请重新选择文件");
  }

  private static void check(boolean valid, String message) {
    if (!valid) throw new ServiceException(400, message);
  }

  @Transactional
  public Map<String, Object> create(CaseCreateReqVO req) {
    CaseKind kind = req.kind();
    require(writePermission(kind));
    String oldOwner = "";
    Long archive = null, resource = null, directory = null, file = null;
    switch (kind) {
      case PROPERTY, HAZARD -> {
        check(req.archiveId() != null, "请选择关联档案");
        archive = req.archiveId();
        Map<String, Object> row =
            db.one(
                "SELECT COALESCE(p.owner_unit,'') owner_unit,a.creator_id"
                    + " FROM heritage_archive a LEFT JOIN heritage_property p ON p.archive_id=a.id"
                    + " WHERE a.id=?",
                archive);
        if (kind == CaseKind.PROPERTY) {
          check(req.fileId() != null && !text(req.newOwner()).isEmpty(), "请上传变更依据并填写新权属单位");
          oldOwner = (String) row.get("ownerUnit");
          check(!oldOwner.equals(text(req.newOwner())), "新旧权属单位须不同");
        } else {
          check(
              Set.of("一级", "二级", "三级").contains(text(req.severity()))
                  && !text(req.category()).isEmpty(),
              "请填写隐患类型与等级");
        }
        file = req.fileId();
      }
      case RESOURCE -> {
        check(req.fileId() != null && req.directoryId() != null, "请选择资源文件和所属目录");
        directory = req.directoryId();
        db.one("SELECT id FROM heritage_directory WHERE id=?", directory);
        file = req.fileId();
      }
      case DOWNLOAD -> {
        check(req.resourceId() != null, "请选择下载资源");
        resource = req.resourceId();
        var selected = get(resource);
        check(
            "RESOURCE".equals(selected.get("kind")) && "已上架".equals(selected.get("status")),
            "仅能申请已上架的资源");
      }
    }
    attach(file);
    String status = digital(kind) ? "待审核" : "待初审";
    long id =
        db.insert(
            "INSERT INTO"
                + " heritage_case(kind,title,description,category,severity,archive_id,old_owner,new_owner,directory_id,file_id,resource_id,creator_id,status,part)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
            kind.name(),
            text(req.title()),
            text(req.description()),
            text(req.category()),
            text(req.severity()),
            archive,
            oldOwner,
            text(req.newOwner()),
            directory,
            file,
            resource,
            CurrentUser.id(),
            status,
            text(req.part()));
    event(id, "提交申请", text(req.description()));
    notifyReviewers(kind, status, id, text(req.title()), archive);
    audit.record("提交业务单", kind.name() + " #" + id);
    return get(id);
  }

  private void event(long id, String action, String note) {
    db.update(
        "INSERT INTO heritage_history(case_id,actor_id,action,note) VALUES(?,?,?,?)",
        id,
        CurrentUser.id(),
        action,
        note);
  }

  /** 不同审级通知不同角色：站长初审、市县两级复核，资源与下载通知资源审核人。 */
  private void notifyReviewers(CaseKind kind, String status, long id, String title, Long archive) {
    if (!PENDING_REVIEW.contains(status)) return;
    String permission = reviewPermission(kind, status, lockedArchiveLevel(kind, status, archive));
    db.update(
        "INSERT INTO heritage_message(user_id,title,case_id) SELECT u.id,?,? FROM sys_user u JOIN"
            + " sys_role_permission p ON u.role_id=p.role_id WHERE u.enabled=1 AND"
            + " p.permission_code=? AND u.id<>?",
        "待处理 #" + id + " · " + title,
        id,
        permission,
        CurrentUser.id());
  }

  /** 锁定流程单后校验申请人、审级与权限。最终复核与产权回写同事务，旧权属变动后须另行申请。 */
  @Transactional
  public Map<String, Object> act(long id, CaseActionReqVO req) {
    Map<String, Object> row = db.one("SELECT * FROM heritage_case WHERE id=? FOR UPDATE", id);
    CaseKind kind = CaseKind.valueOf((String) row.get("kind"));
    String current = (String) row.get("status");
    boolean review =
        req.action() == WorkflowAction.APPROVE || req.action() == WorkflowAction.REJECT;
    if (review) {
      require(readPermission(kind));
      String permission =
          reviewPermission(
              kind,
              current,
              lockedArchiveLevel(
                  kind, current, row.get("archiveId") == null ? null : number(row, "archiveId")));
      String blocked = reviewBlock(kind, row, current, permission);
      if (!blocked.isEmpty()) throw new ServiceException(403, blocked);
    } else {
      require(writePermission(kind));
      if (!mine(row)) throw new ServiceException(403, "只有上报人可以补充或填报此单");
    }
    String next = CaseTransition.next(kind, current, req.action());
    if (req.fileId() != null) {
      check(
          req.action() == WorkflowAction.RECTIFY || req.action() == WorkflowAction.RESUBMIT,
          "仅整改或补充上报可追加材料");
      attach(req.fileId());
    }
    if ("已生效".equals(next)) {
      int affected =
          db.update(
              "UPDATE heritage_property SET owner_unit=?,ownership_status='权属清晰',"
                  + "updated_at=CURRENT_TIMESTAMP(6) WHERE archive_id=? AND owner_unit=?",
              row.get("newOwner"),
              row.get("archiveId"),
              row.get("oldOwner"));
      if (affected != 1) throw new ServiceException(409, "档案权属已更新，请驳回后按最新权属发起新单");
      db.update(
          "UPDATE heritage_archive SET version=version+1,updated_at=CURRENT_TIMESTAMP(6) WHERE"
              + " id=?",
          row.get("archiveId"));
    }
    db.update(
        "UPDATE heritage_case SET status=?,last_reviewer_id=?,updated_at=CURRENT_TIMESTAMP(6) WHERE"
            + " id=?",
        next,
        review ? CurrentUser.id() : null,
        id);
    db.update(
        "INSERT INTO heritage_history(case_id,actor_id,action,note,result_text,file_id)"
            + " VALUES(?,?,?,?,?,?)",
        id,
        CurrentUser.id(),
        next,
        text(req.note()),
        text(req.result()),
        req.fileId());
    db.update(
        "INSERT INTO heritage_message(user_id,title,case_id) VALUES(?,?,?)",
        row.get("creatorId"),
        "#" + id + " " + row.get("title") + " · " + next,
        id);
    notifyReviewers(
        kind,
        next,
        id,
        (String) row.get("title"),
        row.get("archiveId") == null ? null : number(row, "archiveId"));
    audit.record(
        (review && mine(row) ? "系统管理员自审下载申请 · " : "业务流转 · ") + next, kind.name() + " #" + id);
    return get(id);
  }

  /** 上架只公开元数据。实际内容仅签发给申请通过者，或允许核验材料的审核人和提交者。 */
  @Transactional
  public Map<String, Object> content(long id, boolean download) {
    var row = get(id);
    CaseKind kind = CaseKind.valueOf((String) row.get("kind"));
    Long fileId;
    require(readPermission(kind));
    if (download) {
      require("resource:apply");
      if (kind != CaseKind.DOWNLOAD || !mine(row) || !"已通过".equals(row.get("status")))
        throw new ServiceException(403, "须使用本人已通过的下载申请");
      fileId = number(get(number(row, "resourceId")), "fileId");
      event(id, "下载", "通过已批准申请下载文件");
    } else {
      if (!mine(row) && !canReview(kind)) throw new ServiceException(403, "无权读取原始附件");
      if (row.get("fileId") == null) throw new ServiceException(404, "未挂接附件");
      fileId = number(row, "fileId");
    }
    audit.record(download ? "下载已授权资源" : "查看原始附件", "业务单 #" + id);
    return db.one("SELECT name,content FROM heritage_file WHERE id=?", fileId);
  }

  @Transactional
  public Map<String, Object> evidence(long caseId, long historyId) {
    var row = get(caseId);
    CaseKind kind = CaseKind.valueOf((String) row.get("kind"));
    require(readPermission(kind));
    if (!mine(row) && !canReview(kind)) {
      throw new ServiceException(403, "无权读取此单的补充材料");
    }
    var file =
        db.one(
            "SELECT f.name,f.content FROM heritage_history h JOIN heritage_file f ON f.id=h.file_id"
                + " WHERE h.id=? AND h.case_id=?",
            historyId,
            caseId);
    audit.record("查看流转材料", "业务单 #" + caseId);
    return file;
  }
}
