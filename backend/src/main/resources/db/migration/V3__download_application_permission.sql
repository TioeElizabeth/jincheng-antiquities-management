-- 目录浏览和申请下载分别授权，确保只读账号不能创建工作流记录。
INSERT INTO sys_permission (code,name,kind) VALUES ('resource:apply','申请使用已上架资源','BUTTON');
INSERT INTO sys_role_permission(role_id,permission_code)
 SELECT id,'resource:apply' FROM sys_role WHERE code IN ('ADMIN','MANAGER','EDITOR');
