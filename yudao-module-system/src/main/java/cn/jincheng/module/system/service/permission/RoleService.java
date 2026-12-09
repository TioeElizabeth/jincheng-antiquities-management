package cn.jincheng.module.system.service.permission;

import cn.jincheng.module.system.controller.admin.permission.vo.PermissionRespVO;
import cn.jincheng.module.system.controller.admin.permission.vo.RoleCreateReqVO;
import cn.jincheng.module.system.controller.admin.permission.vo.RoleRespVO;
import cn.jincheng.module.system.controller.admin.permission.vo.RoleUpdateReqVO;
import java.util.List;

/** 角色与持久授权管理。 */
public interface RoleService {
  List<RoleRespVO> roles();

  long createRole(RoleCreateReqVO req);

  void editRole(long id, RoleUpdateReqVO req);

  List<PermissionRespVO> permissions();
}
