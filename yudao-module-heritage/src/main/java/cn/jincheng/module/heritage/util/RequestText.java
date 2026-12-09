package cn.jincheng.module.heritage.util;

/** 统一清理业务检索与录入字段的首尾空白。 */
public final class RequestText {
  private RequestText() {}

  public static String text(String value) {
    return value == null ? "" : value.trim();
  }
}
