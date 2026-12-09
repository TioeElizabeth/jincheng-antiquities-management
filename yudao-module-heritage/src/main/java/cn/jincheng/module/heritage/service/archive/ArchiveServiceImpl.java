package cn.jincheng.module.heritage.service.archive;

import static cn.jincheng.module.heritage.util.RequestText.text;

import cn.jincheng.framework.common.audit.AuditRecorder;
import cn.jincheng.framework.common.exception.ServiceException;
import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.framework.security.core.CurrentUser;
import cn.jincheng.module.heritage.controller.admin.archive.vo.*;
import cn.jincheng.module.heritage.dal.mysql.archive.ArchiveMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 档案与产权台账共享同一条主记录。记录权限与版本检查适用于所有写入入口。 */
@Service
public class ArchiveServiceImpl implements ArchiveService {
  private final ArchiveMapper mapper;
  private final AuditRecorder audit;

  public ArchiveServiceImpl(ArchiveMapper mapper, AuditRecorder audit) {
    this.mapper = mapper;
    this.audit = audit;
  }

  public ArchiveRespVO detail(long id) {
    var row = mapper.selectById(id);
    if (row == null) throw new ServiceException(404, "记录不存在");
    return row;
  }

  public PageResult<ArchiveRespVO> search(
      int page, int size, String keyword, Long categoryId, String level, String district) {
    if (page < 1 || size < 1 || size > 100)
      throw new ServiceException(400, "页码须为正数，每页须为 1 至 100 条");
    var filter = new ArchivePageReqVO(text(keyword), categoryId, text(level), text(district));
    return new PageResult<>(
        mapper.selectPage(filter, (long) (page - 1) * size, size), mapper.count(filter));
  }

  public List<ArchivePointRespVO> points() {
    return mapper.selectPoints();
  }

  public String nextCode() {
    return mapper.nextCode();
  }

  @Transactional
  public ArchiveRespVO save(Long id, ArchiveSaveReqVO record) {
    if (id != null) {
      var existing = detail(id);
      if (existing.creatorId() != CurrentUser.id() && !CurrentUser.has("archive:manage"))
        throw new ServiceException(403, "只能修改本人创建的档案");
      if (record.version() == null) throw new ServiceException(400, "编辑时请提交档案版本号");
    }
    if ((record.longitude() == null) != (record.latitude() == null))
      throw new ServiceException(400, "经纬度必须成对填写");
    if (mapper.selectCategory(record.categoryId()) == null)
      throw new ServiceException(404, "分类不存在");
    if (id == null) {
      mapper.insert(record, CurrentUser.id());
      // 同一事务连接读取自增键，避免并发插入取错记录。
      id = mapper.lastInsertId();
      mapper.upsertProperty(id, record);
      audit.record("新增档案", "档案 #" + id);
    } else {
      // 旧调用者省略经纬度时保留旧值，显式提交 updateCoordinates 可以清除坐标。
      boolean coordinates =
          record.longitude() != null || Boolean.TRUE.equals(record.updateCoordinates());
      if (mapper.update(id, record, coordinates) != 1)
        throw new ServiceException(409, "档案已变更，请刷新后重新编辑");
      mapper.upsertProperty(id, record);
      audit.record("修改档案", "档案 #" + id);
    }
    return detail(id);
  }
}
