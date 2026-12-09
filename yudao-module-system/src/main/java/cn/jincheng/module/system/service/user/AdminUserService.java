package cn.jincheng.module.system.service.user;

import cn.jincheng.framework.common.pojo.PageResult;
import cn.jincheng.module.system.controller.admin.auth.vo.AuthPasswordUpdateReqVO;
import cn.jincheng.module.system.controller.admin.user.vo.ProfileUpdateReqVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserCreateReqVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserPageItemRespVO;
import cn.jincheng.module.system.controller.admin.user.vo.UserUpdateReqVO;

/** 账号生命周期、个人资料与密码变更。 */
public interface AdminUserService {
  PageResult<UserPageItemRespVO> users(String keyword, int page, int size);

  long createUser(UserCreateReqVO req);

  void editUser(long id, UserUpdateReqVO req);

  void updateProfile(ProfileUpdateReqVO req);

  void reset(long id, String newPassword);

  void changePassword(AuthPasswordUpdateReqVO req);
}
