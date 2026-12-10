package cn.jincheng.module.heritage.service.workspace;

import static cn.jincheng.module.heritage.util.RequestText.text;

import cn.jincheng.framework.common.audit.AuditRecorder;
import cn.jincheng.framework.common.exception.ServiceException;
import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.framework.security.core.CurrentUser;
import cn.jincheng.module.heritage.controller.admin.archive.vo.CatalogSaveReqVO;
import cn.jincheng.module.heritage.controller.admin.workspace.vo.GuardianSaveReqVO;
import cn.jincheng.module.heritage.dal.mysql.HeritageRepository;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 目录、工作台及组织数据。待办消息逐账号投递，每条已读操作都带接收账号条件。 */
@Service
public class WorkspaceServiceImpl implements WorkspaceService {
  private final HeritageRepository db;
  private final AuditRecorder audit;

  public WorkspaceServiceImpl(HeritageRepository db, AuditRecorder audit) {
    this.db = db;
    this.audit = audit;
  }

  @Transactional(readOnly = true)
  public Map<String, Object> dashboard() {
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("archiveCount", db.count("SELECT COUNT(*) FROM heritage_property"));
    result.put("guardianCount", db.count("SELECT COUNT(*) FROM heritage_guardian"));
    if (CurrentUser.has("workflow:read")) {
      // 最新事项和地图标注只使用当前账号有权查看的隐患。
      String visible =
          " FROM heritage_case c WHERE c.kind='HAZARD' AND (? OR c.creator_id=? OR c.status='已闭环')";
      boolean reviewer = CurrentUser.has("workflow:review");
      result.put(
          "recentHazards",
          db.list(
              "SELECT c.id,c.title,c.status,c.severity,c.updated_at"
                  + visible
                  + " ORDER BY c.updated_at DESC,c.id DESC LIMIT 5",
              reviewer,
              CurrentUser.id()));
      result.put(
          "hazardPointIds",
          db.list(
              "SELECT DISTINCT c.archive_id AS id"
                  + visible
                  + " AND c.archive_id IS NOT NULL AND c.status<>'已闭环'",
              reviewer,
              CurrentUser.id()));
    }
    result.put(
        "resourceCount",
        db.count("SELECT COUNT(*) FROM heritage_case WHERE kind='RESOURCE' AND status='已上架'"));
    result.put(
        "hazardCount",
        db.count("SELECT COUNT(*) FROM heritage_case WHERE kind='HAZARD' AND status<>'已闭环'"));
    String waiting =
        "SELECT COUNT(*) FROM heritage_case c WHERE (c.creator_id=? AND c.status IN"
            + " ('待整改填报','已退回')) OR (c.creator_id<>? AND c.status IN ('待初审','待验收初审') AND ?=1) OR"
            + " (c.creator_id<>? AND c.status IN ('待复核','待验收复核') AND c.last_reviewer_id<>? AND (  "
            + " (COALESCE((SELECT a.level FROM heritage_archive a WHERE a.id=c.archive_id),'') IN"
            + " ('国保','省保','国家级','省级') AND ?=1)   OR (COALESCE((SELECT a.level FROM"
            + " heritage_archive a WHERE a.id=c.archive_id),'') NOT IN ('国保','省保','国家级','省级') AND"
            + " ?=1))) OR (c.creator_id<>? AND c.kind IN ('RESOURCE','DOWNLOAD') AND c.status='待审核'"
            + " AND ?=1)";
    result.put(
        "pendingCount",
        db.count(
            waiting,
            CurrentUser.id(),
            CurrentUser.id(),
            CurrentUser.has("workflow:review:first") ? 1 : 0,
            CurrentUser.id(),
            CurrentUser.id(),
            CurrentUser.has("workflow:review:final:city") ? 1 : 0,
            CurrentUser.has("workflow:review:final:county") ? 1 : 0,
            CurrentUser.id(),
            CurrentUser.has("resource:review") ? 1 : 0));
    result.put(
        "byDistrict",
        db.list(
            "SELECT a.district name,COUNT(*) AS value FROM heritage_property p JOIN"
                + " heritage_archive a ON a.id=p.archive_id GROUP BY a.district ORDER BY COUNT(*)"
                + " DESC,a.district"));
    result.put(
        "byLevel",
        db.list(
            "SELECT a.level name,COUNT(*) AS value FROM heritage_property p JOIN heritage_archive a"
                + " ON a.id=p.archive_id GROUP BY a.level ORDER BY COUNT(*) DESC,a.level"));
    result.put(
        "bySeverity",
        db.list(
            "SELECT severity name,COUNT(*) AS value FROM heritage_case"
                + " WHERE kind='HAZARD' AND status<>'已闭环' GROUP BY severity ORDER BY severity"));
    result.put(
        "byResourceType",
        db.list(
            "SELECT COALESCE(NULLIF(category,''),'其他') name,COUNT(*) AS value FROM heritage_case"
                + " WHERE kind='RESOURCE' AND status='已上架' GROUP BY name ORDER BY value"
                + " DESC,name"));
    String recent = "SELECT id,CONCAT(action,' · ',target) title,created_at FROM sys_audit ";
    result.put(
        "recent",
        CurrentUser.has("system:audit:read")
            ? db.list(recent + "ORDER BY id DESC LIMIT 8")
            : db.list(
                recent + "WHERE username=? ORDER BY id DESC LIMIT 8", CurrentUser.username()));
    return result;
  }

  public List<Map<String, Object>> catalogs(boolean directory) {
    if (!directory) return db.list("SELECT * FROM heritage_category ORDER BY id");
    // 目录汇总遵守资源列表的可见性，待审记录只计入本人或审核人的视图。
    return db.list(
        "SELECT d.*,COUNT(c.id) resource_count,"
            + " COUNT(CASE WHEN c.status='已上架' THEN 1 END) published_count,"
            + " COUNT(CASE WHEN c.status='待审核' THEN 1 END) pending_count"
            + " FROM heritage_directory d LEFT JOIN heritage_case c ON c.directory_id=d.id"
            + " AND ? AND c.kind='RESOURCE' AND (c.status='已上架' OR c.creator_id=? OR ?)"
            + " GROUP BY d.id ORDER BY d.id",
        CurrentUser.has("resource:read"),
        CurrentUser.id(),
        CurrentUser.has("resource:review"));
  }

  /** 移动目录前锁住目录树，禁止将节点移到自身或后代节点下。 */
  @Transactional
  public Map<String, Object> saveCatalog(boolean directory, Long id, CatalogSaveReqVO req) {
    String table = directory ? "heritage_directory" : "heritage_category";
    if (directory && req.parentId() != null) {
      var rows = db.list("SELECT id,parent_id FROM heritage_directory ORDER BY id FOR UPDATE");
      Map<Long, Long> parents = new HashMap<>();
      for (var row : rows) {
        Number parent = (Number) row.get("parentId");
        parents.put(
            ((Number) row.get("id")).longValue(), parent == null ? null : parent.longValue());
      }
      if (!parents.containsKey(req.parentId())) throw new ServiceException(400, "上级目录不存在");
      for (Long parent = req.parentId(); parent != null; parent = parents.get(parent)) {
        if (parent.equals(id)) throw new ServiceException(400, "不可选择自身或下级目录作为上级");
      }
    }
    if (id == null) {
      id =
          directory
              ? db.insert(
                  "INSERT INTO heritage_directory(name,description,parent_id) VALUES(?,?,?)",
                  text(req.name()),
                  text(req.description()),
                  req.parentId())
              : db.insert(
                  "INSERT INTO heritage_category(name,description) VALUES(?,?)",
                  text(req.name()),
                  text(req.description()));
    } else {
      db.one("SELECT id FROM " + table + " WHERE id=?", id);
      if (directory)
        db.update(
            "UPDATE heritage_directory SET name=?,description=?,parent_id=? WHERE id=?",
            text(req.name()),
            text(req.description()),
            req.parentId(),
            id);
      else
        db.update(
            "UPDATE heritage_category SET name=?,description=? WHERE id=?",
            text(req.name()),
            text(req.description()),
            id);
    }
    audit.record(directory ? "保存资源目录" : "保存档案分类", req.name());
    return db.one("SELECT * FROM " + table + " WHERE id=?", id);
  }

  public PageResult<Map<String, Object>> messages(int page, int size) {
    return db.page(
        "m.id,m.title,m.is_read,m.created_at,m.case_id,c.kind",
        "FROM heritage_message m "
            + "LEFT JOIN heritage_case c ON c.id=m.case_id WHERE m.user_id=?",
        "m.id DESC",
        List.of(CurrentUser.id()),
        page,
        size);
  }

  @Transactional
  public void read(Long id) {
    if (id == null)
      db.update(
          "UPDATE heritage_message SET is_read=1 WHERE user_id=? AND is_read=0", CurrentUser.id());
    else {
      db.one("SELECT id FROM heritage_message WHERE user_id=? AND id=?", CurrentUser.id(), id);
      db.update(
          "UPDATE heritage_message SET is_read=1 WHERE user_id=? AND id=?", CurrentUser.id(), id);
    }
  }

  public List<Map<String, Object>> organization() {
    return db.list(
        "SELECT district,unit,COUNT(*) AS members, COUNT(DISTINCT NULLIF(site,'')) AS site_count"
            + " FROM heritage_guardian GROUP BY district,unit ORDER BY district,unit");
  }

  public PageResult<Map<String, Object>> guardians(
      int page, int size, String keyword, String district, String unit) {
    String pattern = "%" + text(keyword) + "%";
    return db.page(
        "*",
        "FROM heritage_guardian WHERE (name LIKE ? OR unit LIKE ? OR site LIKE ?) "
            + "AND (?='' OR district=?) AND (?='' OR unit=?)",
        "district,unit,id",
        List.of(pattern, pattern, pattern, text(district), text(district), text(unit), text(unit)),
        page,
        size);
  }

  @Transactional
  public Map<String, Object> guardian(Long id, GuardianSaveReqVO req) {
    if (id == null)
      id =
          db.insert(
              "INSERT INTO heritage_guardian(name,district,unit,site,phone) VALUES(?,?,?,?,?)",
              text(req.name()),
              text(req.district()),
              text(req.unit()),
              text(req.site()),
              text(req.phone()));
    else {
      db.one("SELECT id FROM heritage_guardian WHERE id=?", id);
      db.update(
          "UPDATE heritage_guardian SET name=?,district=?,unit=?,site=?,phone=? WHERE id=?",
          text(req.name()),
          text(req.district()),
          text(req.unit()),
          text(req.site()),
          text(req.phone()),
          id);
    }
    audit.record("维护文保员", "文保员 #" + id);
    return db.one("SELECT * FROM heritage_guardian WHERE id=?", id);
  }

  @Transactional
  public void removeGuardian(long id) {
    if (db.update("DELETE FROM heritage_guardian WHERE id=?", id) != 1)
      throw new ServiceException(404, "文保员不存在");
    audit.record("移除文保员", "文保员 #" + id);
  }

  @Transactional
  public Map<String, Object> upload(String name, byte[] bytes) {
    if (bytes.length == 0 || bytes.length > 4 * 1024 * 1024)
      throw new ServiceException(400, "请上传不超过 4 MiB 的非空文件");
    if (name == null
        || name.isBlank()
        || name.length() > 200
        || name.contains("/")
        || name.contains("\\")
        || name.chars().anyMatch(Character::isISOControl)) throw new ServiceException(400, "文件名无效");
    long user = CurrentUser.id();
    db.one("SELECT id FROM sys_user WHERE id=? FOR UPDATE", user);
    // 清理本人一日前放弃的临时上传，并限制尚未挂接的附件占用。
    String orphan =
        " creator_id=? AND NOT EXISTS (SELECT 1 FROM heritage_case WHERE file_id=heritage_file.id)"
            + " AND NOT EXISTS (SELECT 1 FROM heritage_history WHERE file_id=heritage_file.id)";
    db.update(
        "DELETE FROM heritage_file WHERE"
            + orphan
            + " AND created_at < CURRENT_TIMESTAMP - INTERVAL 1 DAY",
        user);
    long used = db.count("SELECT COALESCE(SUM(size),0) FROM heritage_file WHERE" + orphan, user);
    if (used + bytes.length > 32 * 1024 * 1024)
      throw new ServiceException(409, "未挂接文件已达上限，请先关联已上传文件");
    long id =
        db.insert(
            "INSERT INTO heritage_file(name,size,content,creator_id) VALUES(?,?,?,?)",
            name,
            bytes.length,
            bytes,
            user);
    return Map.of("id", id, "size", bytes.length, "name", name);
  }
}
