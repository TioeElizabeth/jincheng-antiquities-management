package cn.jincheng.module.system.service.user;

import cn.jincheng.framework.common.exception.ServiceException;
import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.framework.security.core.CurrentUser;
import cn.jincheng.module.system.controller.admin.auth.vo.AuthPasswordUpdateReqVO;
import cn.jincheng.module.system.controller.admin.user.vo.ProfileUpdateReqVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserCreateReqVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserPageItemRespVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserUpdateReqVO;
import cn.jincheng.module.system.dal.dataobject.user.AdminUserDO;
import cn.jincheng.module.system.dal.mysql.permission.SystemAccessMapper;
import cn.jincheng.module.system.service.logger.OperateLogService;
import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 登录信息和授权版本在同一事务中变更，禁止通过修改自身账号或内建管理员角色提升权限。 */
@Service
public class AdminUserServiceImpl implements AdminUserService {
  private final SystemAccessMapper mapper;
  private final PasswordEncoder encoder;
  private final OperateLogService audit;

  public AdminUserServiceImpl(
      SystemAccessMapper mapper, PasswordEncoder encoder, OperateLogService audit) {
    this.mapper = mapper;
    this.encoder = encoder;
    this.audit = audit;
  }

  public static void validatePassword(String password) {
    if (password == null
        || password.isBlank()
        || password.length() < 12
        || password.getBytes(StandardCharsets.UTF_8).length > 72) {
      throw new ServiceException(400, "密码至少 12 个字符，UTF-8 编码最多 72 字节");
    }
  }

  @Transactional(readOnly = true)
  public PageResult<UserPageItemRespVO> users(String keyword, int page, int size) {
    return new PageResult<>(
        mapper.users(keyword, (long) (page - 1) * size, size), mapper.countUsers(keyword));
  }

  @Transactional
  public long createUser(UserCreateReqVO req) {
    requireRole(req.roleId());
    validatePassword(req.password());
    mapper.insertUser(
        req.username(),
        text(req.displayName()),
        encoder.encode(req.password()),
        req.roleId(),
        req.enabled(),
        text(req.phone()),
        text(req.email()),
        blank(req.avatar()),
        sex(req.sex()),
        text(req.unit()),
        text(req.remark()));
    long id = mapper.byUsername(req.username()).id();
    audit.record("创建用户", "用户 #" + id + "，角色 #" + req.roleId());
    return id;
  }

  @Transactional
  public void editUser(long id, UserUpdateReqVO req) {
    requireOtherUser(id);
    // 所有可能撤销管理员资格的事务先锁定同一角色行，再检查当前已启用人数。
    mapper.lockRole(1L);
    requireRole(req.roleId());
    var account = requireUser(id);
    if (account.enabled()
        && account.roleCode().equals("ADMIN")
        && (!req.enabled() || req.roleId() != account.roleId())
        && mapper.enabledAdminCount() <= 1) {
      throw new ServiceException(403, "请保留至少一个启用的系统管理员");
    }
    mapper.updateUser(
        id,
        text(req.displayName()),
        req.roleId(),
        req.enabled(),
        text(req.phone()),
        text(req.email()),
        blank(req.avatar()),
        sex(req.sex()),
        text(req.unit()),
        text(req.remark()));
    audit.record(
        "更新用户",
        "用户 #" + id + "，角色 #" + account.roleId() + " → #" + req.roleId() + "，启用 " + req.enabled());
  }

  /** 本人资料只更新公开字段，不改变角色、启用状态或密码版本。 */
  @Transactional
  public void updateProfile(ProfileUpdateReqVO req) {
    var account = requireUser(CurrentUser.id());
    mapper.updateProfile(
        account.id(),
        text(req.displayName()),
        text(req.phone()),
        text(req.email()),
        blank(req.avatar()),
        sex(req.sex()),
        text(req.unit()),
        text(req.remark()));
    audit.record("更新个人资料", "用户 #" + account.id());
  }

  private static String text(String value) {
    return value == null ? "" : value.trim();
  }

  private static String blank(String value) {
    return value == null || value.isBlank() ? null : value;
  }

  private static String sex(String value) {
    return value == null || value.isBlank() ? "未知" : value;
  }

  @Transactional
  public void reset(long id, String newPassword) {
    requireOtherUser(id);
    updatePassword(requireUser(id), newPassword);
    audit.record("重置密码", "用户 #" + id);
  }

  @Transactional
  public void changePassword(AuthPasswordUpdateReqVO req) {
    var account = requireUser(CurrentUser.id());
    if (req.oldPassword().getBytes(StandardCharsets.UTF_8).length > 72
        || !encoder.matches(req.oldPassword(), account.passwordHash())) {
      throw new ServiceException(403, "原密码错误");
    }
    updatePassword(account, req.newPassword());
    audit.record("修改密码", "所有会话已撤销");
  }

  private void updatePassword(AdminUserDO account, String password) {
    validatePassword(password);
    if (mapper.password(account.id(), account.version(), encoder.encode(password)) != 1) {
      throw new ServiceException(409, "账号已更新，请重新登录后再试");
    }
  }

  private void requireOtherUser(long id) {
    if (id == CurrentUser.id()) throw new ServiceException(403, "不能从管理入口修改自身账号");
  }

  private void requireRole(long id) {
    if (mapper.role(id) == null) throw new ServiceException(400, "角色不存在");
  }

  private AdminUserDO requireUser(long id) {
    var account = mapper.byId(id);
    if (account == null) throw new ServiceException(404, "用户不存在");
    return account;
  }
}
