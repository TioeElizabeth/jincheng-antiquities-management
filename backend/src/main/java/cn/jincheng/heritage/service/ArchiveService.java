package cn.jincheng.heritage.service;

import static cn.jincheng.heritage.controller.vo.BusinessRequests.text;

import cn.jincheng.common.*;
import cn.jincheng.heritage.controller.vo.BusinessRequests.ArchiveSave;
import cn.jincheng.heritage.dal.HeritageRepository;
import cn.jincheng.security.CurrentUser;
import cn.jincheng.system.AuditService;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 古名物档案与产权使用同一份主记录，版本号防止覆写并发编辑。 */
@Service
public class ArchiveService {
  private static final String FROM =
      " FROM heritage_archive a JOIN heritage_category c ON c.id=a.category_id ";
  private final HeritageRepository db;
  private final AuditService audit;

  public ArchiveService(HeritageRepository db, AuditService audit) {
    this.db = db;
    this.audit = audit;
  }

  public Map<String, Object> detail(long id) {
    return db.one("SELECT a.*, c.name category_name" + FROM + "WHERE a.id=?", id);
  }

  public PageResult<Map<String, Object>> search(
      int page, int size, String keyword, Long categoryId, String level, String district) {
    String from =
        FROM + "WHERE (a.name LIKE ? OR a.code LIKE ? OR a.location LIKE ? OR a.owner_unit LIKE ?)";
    String pattern = "%" + text(keyword) + "%";
    List<Object> args = new ArrayList<>(List.of(pattern, pattern, pattern, pattern));
    if (categoryId != null) {
      from += " AND a.category_id=?";
      args.add(categoryId);
    }
    if (!text(level).isEmpty()) {
      from += " AND a.level=?";
      args.add(level);
    }
    if (!text(district).isEmpty()) {
      from += " AND a.district=?";
      args.add(district);
    }
    return db.page(
        "a.*,c.name category_name", from, "a.updated_at DESC,a.id DESC", args, page, size);
  }

  public List<Map<String, Object>> points() {
    return db.list(
        "SELECT id,code,name,level,district,longitude,latitude,owner_unit,ownership_status FROM"
            + " heritage_archive WHERE longitude IS NOT NULL ORDER BY id");
  }

  @Transactional
  public Map<String, Object> save(Long id, ArchiveSave body) {
    if (id != null) {
      var existing = detail(id);
      if (((Number) existing.get("creatorId")).longValue() != CurrentUser.id()
          && !CurrentUser.has("archive:manage")) {
        throw new BizException(403, "只能修改本人创建的档案");
      }
      if (body.version() == null) {
        throw new BizException(400, "编辑时请提交档案版本号");
      }
    }
    if ((body.longitude() == null) != (body.latitude() == null))
      throw new BizException(400, "经纬度必须成对填写");
    db.one("SELECT id FROM heritage_category WHERE id=?", body.categoryId());
    List<Object> fields =
        new ArrayList<>(
            Arrays.asList(
                text(body.code()),
                text(body.name()),
                body.categoryId(),
                text(body.district()),
                text(body.location()),
                text(body.level()),
                text(body.ownerUnit()),
                text(body.ownership()),
                text(body.ownershipStatus()),
                body.area(),
                text(body.description()),
                body.longitude(),
                body.latitude()));
    if (id == null) {
      fields.add(CurrentUser.id());
      id =
          db.insert(
              "INSERT INTO"
                  + " heritage_archive(code,name,category_id,district,location,level,owner_unit,ownership,ownership_status,area,description,longitude,latitude,creator_id)"
                  + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
              fields.toArray());
      audit.record("新增档案", "档案 #" + id);
    } else {
      // 旧客户端省略坐标时保留原值；新版显式提交 updateCoordinates 可清除两项。
      boolean updateCoordinates =
          body.longitude() != null || Boolean.TRUE.equals(body.updateCoordinates());
      fields.add(fields.size() - 2, updateCoordinates);
      fields.add(fields.size() - 1, updateCoordinates);
      fields.add(id);
      fields.add(body.version());
      int updated =
          db.update(
              "UPDATE heritage_archive SET"
                  + " code=?,name=?,category_id=?,district=?,location=?,level=?,"
                  + "owner_unit=?,ownership=?,ownership_status=?,area=?,description=?,longitude=IF(?,?,longitude),latitude=IF(?,?,latitude),version=version+1,updated_at=CURRENT_TIMESTAMP(6)"
                  + " WHERE id=? AND version=?",
              fields.toArray());
      if (updated == 0) throw new BizException(409, "档案已变更，请刷新后重新编辑");
      audit.record("修改档案", "档案 #" + id);
    }
    return detail(id);
  }
}
