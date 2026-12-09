package cn.jincheng.framework.common.pojo;

/** 管理接口的统一响应，错误同时使用相应 HTTP 状态码。 */
public record CommonResult<T>(int code, String message, T data) {
  public static <T> CommonResult<T> ok(T data) {
    return new CommonResult<>(0, "成功", data);
  }

  public static CommonResult<Void> error(int status, String message) {
    return new CommonResult<>(status, message, null);
  }
}
