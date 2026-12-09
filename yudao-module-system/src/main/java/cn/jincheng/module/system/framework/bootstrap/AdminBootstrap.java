package cn.jincheng.module.system.framework.bootstrap;

import cn.jincheng.module.system.dal.mysql.permission.SystemAccessMapper;
import cn.jincheng.module.system.service.user.AdminUserServiceImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** 首次启动以管理员角色行为互斥锁，在空用户表中创建唯一引导账号。 */
@Component
public class AdminBootstrap implements ApplicationRunner {
  private final SystemAccessMapper mapper;
  private final PasswordEncoder encoder;
  private final String username;
  private final String password;

  public AdminBootstrap(
      SystemAccessMapper mapper,
      PasswordEncoder encoder,
      @Value("${ADMIN_USERNAME:admin}") String username,
      @Value("${ADMIN_PASSWORD:}") String password) {
    this.mapper = mapper;
    this.encoder = encoder;
    this.username = username;
    this.password = password;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    mapper.lockRole(1L);
    if (mapper.userCount() != 0) return;
    if (!username.matches("[a-zA-Z0-9_.-]{3,40}"))
      throw new IllegalStateException("ADMIN_USERNAME 格式不正确");
    AdminUserServiceImpl.validatePassword(password);
    mapper.insertUser(username, "系统管理员", encoder.encode(password), 1L, true, "", "", null, "未知", "市文物局", "");
    mapper.audit(username, "初始化管理员", "首次启动");
  }
}
