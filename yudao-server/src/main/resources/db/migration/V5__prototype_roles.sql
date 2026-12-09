-- 分别登记业务发起、文化站初审和市县复核权限。授权升级在 V6 统一执行。
INSERT INTO sys_permission(code,name,kind) VALUES
 ('property:write','发起产权变更','BUTTON'),
 ('hazard:write','上报隐患及填报整改','BUTTON'),
 ('workflow:review:first','文化站初审','BUTTON'),
 ('workflow:review:final:city','市局文物科复核','BUTTON'),
 ('workflow:review:final:county','县局管理科复核','BUTTON');
