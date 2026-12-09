package cn.jincheng.module.heritage.dal.mysql.archive;

import cn.jincheng.module.heritage.controller.admin.archive.vo.*;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 档案的绑定参数查询与版本化写入，由服务层统一控制事务与记录授权。 */
@Mapper
public interface ArchiveMapper {
  ArchiveRespVO selectById(long id);

  List<ArchivePointRespVO> selectPoints();

  long count(@Param("filter") ArchivePageReqVO filter);

  List<ArchiveRespVO> selectPage(
      @Param("filter") ArchivePageReqVO filter,
      @Param("offset") long offset,
      @Param("size") int size);

  Long selectCategory(long id);

  String nextCode();

  void insert(@Param("record") ArchiveSaveReqVO record, @Param("actor") long actor);

  long lastInsertId();

  void upsertProperty(@Param("archiveId") long archiveId, @Param("record") ArchiveSaveReqVO record);

  int update(
      @Param("id") long id,
      @Param("record") ArchiveSaveReqVO record,
      @Param("coordinates") boolean coordinates);
}
