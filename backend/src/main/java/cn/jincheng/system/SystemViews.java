package cn.jincheng.system;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/** 系统管理接口专用输入及输出，密码摘要仅供认证服务内部查询。 */
public final class SystemViews {
  private SystemViews() {}

  public record LoginReq(
      @NotBlank @Size(max = 40) String username, @NotBlank @Size(max = 72) String password) {}

  public record PasswordReq(
      @NotBlank @Size(max = 72) String oldPassword,
      @NotNull @Size(min = 12, max = 72) String newPassword) {}

  public record ResetReq(@NotNull @Size(min = 12, max = 72) String newPassword) {}

  public record UserCreate(
      @NotNull @Pattern(regexp = "[a-zA-Z0-9_.-]{3,40}") String username,
      @NotBlank @Size(max = 64) String displayName,
      @NotNull @Size(min = 12, max = 72) String password,
      @Positive long roleId,
      @NotNull Boolean enabled) {}

  public record UserEdit(
      @NotBlank @Size(max = 64) String displayName,
      @Positive long roleId,
      @NotNull Boolean enabled) {}

  public record RoleCreate(
      @NotNull @Pattern(regexp = "[A-Z][A-Z0-9_]{1,39}") String code,
      @NotBlank @Size(max = 64) String name,
      @NotNull @Size(max = 200) Set<@NotBlank String> permissions) {}

  public record RoleEdit(
      @NotBlank @Size(max = 64) String name,
      @NotNull @Size(max = 200) Set<@NotBlank String> permissions) {}

  public record Account(
      long id,
      String username,
      String displayName,
      boolean enabled,
      String passwordHash,
      long version,
      long roleId,
      String roleName,
      String roleCode,
      long roleVersion) {}

  public record UserRow(
      long id,
      String username,
      String displayName,
      boolean enabled,
      long roleId,
      String roleName) {}

  public record UserInfo(
      long id,
      String username,
      String displayName,
      long roleId,
      String roleName,
      Set<String> permissions) {}

  public record LoginResp(String token, UserInfo user) {}

  public record RoleRow(long id, String code, String name) {}

  public record RoleView(long id, String code, String name, List<String> permissions) {}

  public record Permission(String code, String name, String kind) {}

  public record AuditRow(
      long id, String username, String action, String target, LocalDateTime createdAt) {}
}
