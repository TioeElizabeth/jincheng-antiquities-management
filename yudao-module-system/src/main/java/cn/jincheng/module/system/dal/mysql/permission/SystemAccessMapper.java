package cn.jincheng.module.system.dal.mysql.permission;

import cn.jincheng.module.system.controller.admin.logger.vo.OperateLogRespVO;
import cn.jincheng.module.system.controller.admin.permission.vo.PermissionRespVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserPageItemRespVO;
import cn.jincheng.module.system.dal.dataobject.permission.RoleDO;
import cn.jincheng.module.system.dal.dataobject.user.AdminUserDO;
import java.util.List;
import org.apache.ibatis.annotations.*;

/** 系统数据访问。所有用户输入通过预编译参数绑定。 */
@Mapper
public interface SystemAccessMapper {
  String ACCOUNT =
      """
      SELECT u.id,u.username,u.display_name,u.enabled,u.password_hash,u.version,
             u.role_id,r.name AS role_name,r.code AS role_code,r.version AS role_version,
             u.phone,u.email,u.avatar,u.sex,u.unit,u.remark
      FROM sys_user u JOIN sys_role r ON r.id=u.role_id
      """;
  String MATCH_USER =
      " WHERE u.username LIKE CONCAT('%',#{keyword},'%') OR u.display_name LIKE"
          + " CONCAT('%',#{keyword},'%') OR u.phone LIKE CONCAT('%',#{keyword},'%')"
          + " OR u.email LIKE CONCAT('%',#{keyword},'%') ";
  String MATCH_LOG =
      " WHERE username LIKE CONCAT('%',#{keyword},'%') OR action LIKE CONCAT('%',#{keyword},'%') OR"
          + " target LIKE CONCAT('%',#{keyword},'%') ";

  @Select(ACCOUNT + " WHERE u.username=#{name}")
  AdminUserDO byUsername(String name);

  @Select(ACCOUNT + " WHERE u.id=#{id}")
  AdminUserDO byId(long id);

  @Select("SELECT id,code,name FROM sys_role WHERE id=#{id} FOR UPDATE")
  RoleDO lockRole(long id);

  @Select("SELECT COUNT(*) FROM sys_user")
  long userCount();

  @Select("SELECT COUNT(*) FROM sys_user WHERE role_id=1 AND enabled=TRUE")
  long enabledAdminCount();

  @Select("SELECT COUNT(*) FROM sys_user u" + MATCH_USER)
  long countUsers(String keyword);

  @Select(
      "SELECT u.id,u.username,u.display_name,u.enabled,u.role_id,r.name AS role_name,"
          + "u.phone,u.email,u.avatar,u.sex,u.unit,u.remark FROM sys_user"
          + " u JOIN sys_role r ON r.id=u.role_id"
          + MATCH_USER
          + "ORDER BY u.id LIMIT #{size} OFFSET #{offset}")
  List<UserPageItemRespVO> users(String keyword, long offset, int size);

  @Insert(
      "INSERT INTO sys_user(username,display_name,password_hash,role_id,enabled,phone,email,avatar,sex,unit,remark)"
          + " VALUES(#{username},#{displayName},#{hash},#{roleId},#{enabled},#{phone},#{email},#{avatar},#{sex},#{unit},#{remark})")
  void insertUser(
      String username,
      String displayName,
      String hash,
      long roleId,
      boolean enabled,
      String phone,
      String email,
      String avatar,
      String sex,
      String unit,
      String remark);

  @Update(
      "UPDATE sys_user SET"
          + " display_name=#{name},"
          + "version=version + CASE WHEN role_id=#{roleId} AND enabled=#{enabled} THEN 0 ELSE 1 END,"
          + "role_id=#{roleId},enabled=#{enabled},phone=#{phone},email=#{email},"
          + "avatar=#{avatar},sex=#{sex},unit=#{unit},remark=#{remark}"
          + " WHERE id=#{id}")
  int updateUser(
      long id,
      String name,
      long roleId,
      boolean enabled,
      String phone,
      String email,
      String avatar,
      String sex,
      String unit,
      String remark);

  @Update(
      "UPDATE sys_user SET display_name=#{name},phone=#{phone},email=#{email},avatar=#{avatar},"
          + "sex=#{sex},unit=#{unit},remark=#{remark} WHERE id=#{id}")
  int updateProfile(
      long id,
      String name,
      String phone,
      String email,
      String avatar,
      String sex,
      String unit,
      String remark);

  @Update(
      "UPDATE sys_user SET password_hash=#{hash},version=version+1 WHERE id=#{id} AND"
          + " version=#{version}")
  int password(long id, long version, String hash);

  @Select("SELECT id,code,name FROM sys_role ORDER BY id")
  List<RoleDO> roles();

  @Select("SELECT id,code,name FROM sys_role WHERE id=#{id}")
  RoleDO role(long id);

  @Insert("INSERT INTO sys_role(code,name) VALUES(#{code},#{name})")
  void insertRole(String code, String name);

  @Select("SELECT id FROM sys_role WHERE code=#{code}")
  long roleId(String code);

  @Update("UPDATE sys_role SET name=#{name},version=version+1 WHERE id=#{id}")
  void updateRole(long id, String name);

  @Select("SELECT code,name,kind FROM sys_permission ORDER BY code")
  List<PermissionRespVO> permissions();

  @Select(
      "SELECT permission_code FROM sys_role_permission WHERE role_id=#{id} ORDER BY"
          + " permission_code")
  List<String> grants(long id);

  @Delete("DELETE FROM sys_role_permission WHERE role_id=#{id}")
  void clearGrants(long id);

  @Insert("INSERT INTO sys_role_permission(role_id,permission_code) VALUES(#{id},#{code})")
  void grant(long id, String code);

  @Insert("INSERT INTO sys_audit(username,action,target) VALUES(#{username},#{action},#{target})")
  void audit(String username, String action, String target);

  @Select("SELECT COUNT(*) FROM sys_audit" + MATCH_LOG)
  long countAudit(String keyword);

  @Select(
      "SELECT id,username,action,target,created_at FROM sys_audit"
          + MATCH_LOG
          + "ORDER BY id DESC LIMIT #{size} OFFSET #{offset}")
  List<OperateLogRespVO> audits(String keyword, long offset, int size);
}
