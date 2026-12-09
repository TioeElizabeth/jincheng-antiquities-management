package cn.jincheng.framework.common.audit;

/** 记录当前请求主体的操作，由系统模块持久化。 */
public interface AuditRecorder {
  void record(String action, String target);
}
