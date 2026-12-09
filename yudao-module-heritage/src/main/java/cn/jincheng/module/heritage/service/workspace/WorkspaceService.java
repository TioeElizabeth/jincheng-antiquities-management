package cn.jincheng.module.heritage.service.workspace;

import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.module.heritage.controller.admin.archive.vo.CatalogSaveReqVO;
import cn.jincheng.module.heritage.controller.admin.workspace.vo.GuardianSaveReqVO;
import java.util.*;

/** 晋城古名居统计、目录、消息与组织服务。 */
public interface WorkspaceService {
  Map<String, Object> dashboard();

  List<Map<String, Object>> catalogs(boolean directory);

  Map<String, Object> saveCatalog(boolean directory, Long id, CatalogSaveReqVO req);

  PageResult<Map<String, Object>> messages(int page, int size);

  void read(Long id);

  List<Map<String, Object>> organization();

  PageResult<Map<String, Object>> guardians(
      int page, int size, String keyword, String district, String unit);

  Map<String, Object> guardian(Long id, GuardianSaveReqVO req);

  void removeGuardian(long id);

  Map<String, Object> upload(String name, byte[] bytes);
}
