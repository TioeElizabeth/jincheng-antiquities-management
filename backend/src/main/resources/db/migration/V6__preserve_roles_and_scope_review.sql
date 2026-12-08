-- 只为新建角色分配默认值，保留部署方已调整的账号、角色绑定与授权。
CREATE TEMPORARY TABLE new_role (code VARCHAR(40) PRIMARY KEY, name VARCHAR(64) NOT NULL);
INSERT INTO new_role VALUES
 ('MANAGER','业务管理员'),
 ('EDITOR','业务录入员'),
 ('VIEWER','只读查看员'),
 ('CITY_CHIEF','市文物局文物科科长'),
 ('COUNTY_CHIEF','县文物局管理科科长'),
 ('STATION_CHIEF','文化站站长'),
 ('GUARDIAN','文保员');
DELETE n FROM new_role n JOIN sys_role r ON r.code=n.code;
INSERT INTO sys_role(code,name) SELECT code,name FROM new_role;

INSERT INTO sys_role_permission(role_id,permission_code)
 SELECT r.id,p.code FROM new_role n JOIN sys_role r ON n.code=r.code JOIN sys_permission p ON
 (r.code='MANAGER' AND p.code IN ('dashboard:read','archive:read','archive:write','archive:manage','category:manage','workflow:read','workflow:write','workflow:review','resource:read','resource:apply','resource:write','resource:review','organization:read','organization:manage'))
 OR  (r.code='EDITOR' AND p.code IN ('dashboard:read','archive:read','archive:write','workflow:read','workflow:write','resource:read','resource:write','resource:apply','organization:read'))
 OR  (r.code='VIEWER' AND p.code IN ('dashboard:read','archive:read','workflow:read','resource:read','organization:read'))
 OR  (r.code='CITY_CHIEF' AND p.code IN ('dashboard:read','archive:read','archive:write','archive:manage','category:manage','workflow:read','workflow:review','workflow:review:final:city','resource:read','resource:apply','resource:write','resource:review','organization:read','organization:manage'))
 OR  (r.code='COUNTY_CHIEF' AND p.code IN ('dashboard:read','archive:read','archive:write','archive:manage','workflow:read','workflow:review','workflow:review:final:county','resource:read','resource:apply','resource:write','resource:review','organization:read'))
 OR  (r.code='STATION_CHIEF' AND p.code IN ('dashboard:read','archive:read','archive:write','workflow:read','workflow:review','workflow:review:first','property:write','hazard:write','resource:read','resource:apply','organization:read'))
 OR  (r.code='GUARDIAN' AND p.code IN ('dashboard:read','archive:read','workflow:read','hazard:write','resource:read','resource:apply'));
DROP TEMPORARY TABLE new_role;

-- 原有综合发起权转成两种发起权，原通用审核权升级为三个审批环节。
-- 已配置岗位审级的角色保留其边界。权限与版本同次迁移生效。
INSERT IGNORE INTO sys_role_permission(role_id,permission_code)
 SELECT old.role_id,p.code FROM sys_role_permission old JOIN sys_permission p ON p.code IN ('property:write','hazard:write')
 WHERE old.permission_code='workflow:write';
INSERT IGNORE INTO sys_role_permission(role_id,permission_code)
 SELECT old.role_id,p.code FROM sys_role_permission old JOIN sys_permission p ON p.code IN
 ('workflow:review:first','workflow:review:final:city','workflow:review:final:county')
 WHERE old.permission_code='workflow:review' AND NOT EXISTS
 (SELECT 1 FROM sys_role_permission scoped WHERE scoped.role_id=old.role_id AND scoped.permission_code LIKE 'workflow:review:%');
-- 从旧版的组合开关迁移后，以细粒度权限作为唯一的授权来源。
DELETE FROM sys_role_permission WHERE permission_code='workflow:write';
DELETE FROM sys_permission WHERE code='workflow:write';
UPDATE sys_role SET version=version+1;
UPDATE heritage_case SET status='待整改填报' WHERE kind='HAZARD' AND status='待整改';

-- 早期私有演示库曾给四个测试账号复制管理员摘要。仅停用同时匹配岗位、账号和同一摘要的记录。
UPDATE sys_user u JOIN sys_role r ON r.id=u.role_id
 JOIN sys_user a ON a.password_hash=u.password_hash JOIN sys_role ar ON ar.id=a.role_id AND ar.code='ADMIN'
 SET u.enabled=0,u.version=u.version+1 WHERE u.enabled=1 AND
 ((u.username='city' AND r.code='CITY_CHIEF') OR (u.username='county' AND r.code='COUNTY_CHIEF')
 OR (u.username='station' AND r.code='STATION_CHIEF') OR (u.username='guardian' AND r.code='GUARDIAN'));
