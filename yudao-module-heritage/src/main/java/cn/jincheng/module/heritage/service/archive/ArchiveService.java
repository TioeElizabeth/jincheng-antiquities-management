package cn.jincheng.module.heritage.service.archive;

import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.module.heritage.controller.admin.archive.vo.*;
import java.util.*;

/** 晋城古名居档案服务。 */
public interface ArchiveService {
  ArchiveRespVO detail(long id);

  PageResult<ArchiveRespVO> search(
      int page, int size, String keyword, Long categoryId, String level, String district);

  List<ArchivePointRespVO> points();

  String nextCode();

  ArchiveRespVO save(Long id, ArchiveSaveReqVO body);
}
