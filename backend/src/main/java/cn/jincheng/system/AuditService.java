package cn.jincheng.system;

import cn.jincheng.security.CurrentUser;
import org.springframework.stereotype.Service;

/** 写入关键事件。业务写入和相应成功审计共享调用方事务。 */
@Service
public class AuditService {
    private final SystemMapper mapper;

    public AuditService(SystemMapper mapper) {
        this.mapper = mapper;
    }

    public void record(String action, String target) {
        recordAs(CurrentUser.username(), action, target);
    }

    public void recordAs(String username, String action, String target) {
        mapper.audit(username, action, target.substring(0, Math.min(255, target.length())));
    }
}
