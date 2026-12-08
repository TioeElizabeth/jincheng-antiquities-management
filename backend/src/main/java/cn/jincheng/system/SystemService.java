package cn.jincheng.system;

import cn.jincheng.common.*;
import cn.jincheng.security.CurrentUser;
import cn.jincheng.system.SystemViews.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 登录信息和授权版本在同一事务中变更，禁止通过修改自身账号或内建管理员角色提升权限。 */
@Service
public class SystemService {
    private final SystemMapper mapper;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    public SystemService(SystemMapper mapper, PasswordEncoder encoder, AuditService audit) {
        this.mapper = mapper;
        this.encoder = encoder;
        this.audit = audit;
    }

    public static void validatePassword(String password) {
        if (password == null || password.isBlank() || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BizException(400,"密码至少 12 个字符，UTF-8 编码最多 72 字节");
        }
    }

    @Transactional(readOnly=true)
    public PageResult<UserRow> users(String keyword,int page,int size) {
        return new PageResult<>(mapper.users(keyword,(long)(page-1)*size,size),mapper.countUsers(keyword));
    }

    @Transactional
    public long createUser(UserCreate req) {
        requireRole(req.roleId());
        validatePassword(req.password());
        mapper.insertUser(req.username(),req.displayName(),encoder.encode(req.password()),req.roleId(),req.enabled());
        long id = mapper.byUsername(req.username()).id();
        audit.record("创建用户","用户 #" + id + "，角色 #" + req.roleId());
        return id;
    }

    @Transactional
    public void editUser(long id,UserEdit req) {
        requireOtherUser(id);
        // 所有可能撤销管理员资格的事务先锁定同一角色行，再检查当前已启用人数。
        mapper.lockRole(1L);
        requireRole(req.roleId());
        var account = requireUser(id);
        if (account.enabled() && account.roleCode().equals("ADMIN")
                && (!req.enabled() || req.roleId() != account.roleId()) && mapper.enabledAdminCount() <= 1) {
            throw new BizException(403,"请保留至少一个启用的系统管理员");
        }
        mapper.updateUser(id,req.displayName(),req.roleId(),req.enabled());
        audit.record("更新用户","用户 #" + id + "，角色 #" + account.roleId() + " → #" + req.roleId() + "，启用 " + req.enabled());
    }

    @Transactional
    public void reset(long id,String newPassword) {
        requireOtherUser(id);
        updatePassword(requireUser(id),newPassword);
        audit.record("重置密码","用户 #" + id);
    }

    @Transactional
    public void changePassword(PasswordReq req) {
        var account = requireUser(CurrentUser.id());
        if (req.oldPassword().getBytes(StandardCharsets.UTF_8).length > 72 || !encoder.matches(req.oldPassword(),account.passwordHash())) {
            throw new BizException(403,"原密码错误");
        }
        updatePassword(account,req.newPassword());
        audit.record("修改密码","所有会话已撤销");
    }

    private void updatePassword(Account account,String password) {
        validatePassword(password);
        if (mapper.password(account.id(),account.version(),encoder.encode(password)) != 1) {
            throw new BizException(409,"账号已更新，请重新登录后再试");
        }
    }

    @Transactional(readOnly=true)
    public List<RoleView> roles() {
        return mapper.roles().stream().map(r -> new RoleView(r.id(),r.code(),r.name(),mapper.grants(r.id()))).toList();
    }

    @Transactional
    public long createRole(RoleCreate req) {
        validateGrants(req.permissions());
        mapper.insertRole(req.code(),req.name());
        long id = mapper.roleId(req.code());
        replaceGrants(id,req.permissions());
        audit.record("创建角色",req.code());
        return id;
    }

    @Transactional
    public void editRole(long id,RoleEdit req) {
        var role = mapper.lockRole(id);
        if (role == null) throw new BizException(404,"角色不存在");
        if (role.code().equals("ADMIN")) throw new BizException(403,"系统管理员角色受保护");
        validateGrants(req.permissions());
        var before = Set.copyOf(mapper.grants(id));
        mapper.updateRole(id,req.name());
        replaceGrants(id,req.permissions());
        before.stream().filter(code -> !req.permissions().contains(code)).forEach(code -> audit.record("撤销权限",role.code() + " / " + code));
        audit.record("更新角色",role.code());
    }

    private void replaceGrants(long id,Set<String> permissions) {
        mapper.clearGrants(id);
        for (String code : permissions) mapper.grant(id,code);
        for (String code : permissions) audit.record("设置角色权限","角色 #" + id + " / " + code);
    }

    private void validateGrants(Set<String> grants) {
        if (grants.contains("system:user:manage") || grants.contains("system:role:manage")) {
            throw new BizException(403,"账号和授权管理仅授予系统管理员");
        }
        Set<String> known = mapper.permissions().stream().map(Permission::code).collect(Collectors.toSet());
        if (!known.containsAll(grants)) throw new BizException(400,"包含未登记的权限");
    }

    public List<Permission> permissions() {
        return mapper.permissions();
    }

    @Transactional(readOnly=true)
    public PageResult<AuditRow> audits(String keyword,int page,int size) {
        return new PageResult<>(mapper.audits(keyword,(long)(page-1)*size,size),mapper.countAudit(keyword));
    }

    private void requireOtherUser(long id) {
        if (id == CurrentUser.id()) throw new BizException(403,"不能从管理入口修改自身账号");
    }

    private void requireRole(long id) {
        if (mapper.role(id) == null) throw new BizException(400,"角色不存在");
    }

    private Account requireUser(long id) {
        var account = mapper.byId(id);
        if (account == null) throw new BizException(404,"用户不存在");
        return account;
    }
}
