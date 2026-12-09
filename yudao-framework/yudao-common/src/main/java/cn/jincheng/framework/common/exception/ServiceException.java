package cn.jincheng.framework.common.exception;

/** 可向调用者公开的业务异常。 */
public class ServiceException extends RuntimeException {
  private final int status;

  public ServiceException(int status, String message) {
    super(message);
    this.status = status;
  }

  public int status() {
    return status;
  }
}
