package cn.jincheng.module.system.service.permission;

import cn.jincheng.framework.common.exception.ServiceException;
import cn.jincheng.module.system.controller.admin.permission.vo.PermissionRespVO;
import cn.jincheng.module.system.controller.admin.permission.vo.RoleCreateReqVO;
import cn.jincheng.module.system.controller.admin.permission.vo.RoleRespVO;
import cn.jincheng.module.system.controller.admin.permission.vo.RoleUpdateReqVO;
import cn.jincheng.module.system.dal.mysql.permission.SystemAccessMapper;
import cn.jincheng.module.system.service.logger.OperateLogService;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 权限集合与角色版本在同一事务中修改。 */
@Service
public class RoleServiceImpl implements RoleService {
  private final SystemAccessMapper mapper;
  private final OperateLogService audit;

  public RoleServiceImpl(SystemAccessMapper mapper, OperateLogService audit) {
    this.mapper = mapper;
    this.audit = audit;
  }

  @Transactional(readOnly = true)
  public List<RoleRespVO> roles() {
    return mapper.roles().stream()
        .map(r -> new RoleRespVO(r.id(), r.code(), r.name(), mapper.grants(r.id())))
        .toList();
  }

  @Transactional
  public long createRole(RoleCreateReqVO req) {
    validateGrants(req.permissions());
    mapper.insertRole(req.code(), req.name());
    long id = mapper.roleId(req.code());
    replaceGrants(id, req.permissions());
    audit.record("创建角色", req.code());
    return id;
  }

  @Transactional
  public void editRole(long id, RoleUpdateReqVO req) {
    var role = mapper.lockRole(id);
    if (role == null) throw new ServiceException(404, "角色不存在");
    if (role.code().equals("ADMIN")) throw new ServiceException(403, "系统管理员角色受保护");
    validateGrants(req.permissions());
    var before = Set.copyOf(mapper.grants(id));
    mapper.updateRole(id, req.name());
    replaceGrants(id, req.permissions());
    before.stream()
        .filter(code -> !req.permissions().contains(code))
        .forEach(code -> audit.record("撤销权限", role.code() + " / " + code));
    audit.record("更新角色", role.code());
  }

  private void replaceGrants(long id, Set<String> permissions) {
    mapper.clearGrants(id);
    for (String code : permissions) mapper.grant(id, code);
    for (String code : permissions) audit.record("设置角色权限", "角色 #" + id + " / " + code);
  }

  private void validateGrants(Set<String> grants) {
    if (grants.contains("system:user:manage") || grants.contains("system:role:manage")) {
      throw new ServiceException(403, "账号和授权管理仅授予系统管理员");
    }
    Set<String> known =
        mapper.permissions().stream().map(PermissionRespVO::code).collect(Collectors.toSet());
    if (!known.containsAll(grants)) throw new ServiceException(400, "包含未登记的权限");
  }

  public List<PermissionRespVO> permissions() {
    return mapper.permissions();
  }
}
