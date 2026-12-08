package cn.jincheng.common;

/** 可向调用者公开的业务异常。 */
public class BizException extends RuntimeException {
    private final int status;

    public BizException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
