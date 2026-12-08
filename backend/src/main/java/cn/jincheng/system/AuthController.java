package cn.jincheng.system;

import cn.jincheng.common.ApiResponse;
import cn.jincheng.security.*;
import cn.jincheng.system.SystemViews.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** 登录会话与本人凭证管理。 */
@Tag(name="身份认证")
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final SessionService sessions;
    private final SystemService system;

    public AuthController(SessionService sessions, SystemService system) {
        this.sessions = sessions;
        this.system = system;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResp> login(@Valid @RequestBody LoginReq request) {
        return ApiResponse.ok(sessions.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserInfo> me() {
        return ApiResponse.ok(CurrentUser.get());
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestHeader("Authorization") String header) {
        sessions.logout(header.substring(7));
        return ApiResponse.ok(null);
    }

    @PutMapping("/password")
    public ApiResponse<Void> password(@Valid @RequestBody PasswordReq request) {
        system.changePassword(request);
        return ApiResponse.ok(null);
    }
}
