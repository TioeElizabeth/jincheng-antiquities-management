package cn.jincheng.module.system.controller.admin.auth;

import cn.jincheng.framework.common.pojo.CommonResult;
import cn.jincheng.framework.security.core.CurrentUser;
import cn.jincheng.framework.security.core.LoginUser;
import cn.jincheng.module.system.controller.admin.auth.vo.AuthLoginReqVO;
import cn.jincheng.module.system.controller.admin.auth.vo.AuthLoginRespVO;
import cn.jincheng.module.system.controller.admin.auth.vo.AuthPasswordUpdateReqVO;
import cn.jincheng.module.system.controller.admin.user.vo.ProfileUpdateReqVO;
import cn.jincheng.module.system.service.auth.SessionService;
import cn.jincheng.module.system.service.user.AdminUserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** 登录会话与本人凭证管理。 */
@Tag(name = "身份认证")
@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final SessionService sessions;
  private final AdminUserService system;

  public AuthController(SessionService sessions, AdminUserService system) {
    this.sessions = sessions;
    this.system = system;
  }

  @PostMapping("/login")
  public CommonResult<AuthLoginRespVO> login(@Valid @RequestBody AuthLoginReqVO request) {
    return CommonResult.ok(sessions.login(request));
  }

  @GetMapping("/me")
  public CommonResult<LoginUser> me() {
    return CommonResult.ok(CurrentUser.get());
  }

  @PostMapping("/logout")
  public CommonResult<Void> logout(@RequestHeader("Authorization") String header) {
    sessions.logout(header.substring(7));
    return CommonResult.ok(null);
  }

  @PutMapping("/profile")
  public CommonResult<Void> profile(@Valid @RequestBody ProfileUpdateReqVO request) {
    system.updateProfile(request);
    return CommonResult.ok(null);
  }

  @PutMapping("/password")
  public CommonResult<Void> password(@Valid @RequestBody AuthPasswordUpdateReqVO request) {
    system.changePassword(request);
    return CommonResult.ok(null);
  }
}
