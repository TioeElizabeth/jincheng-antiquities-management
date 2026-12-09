-- 录入人和每笔审批记录都绑定真实账号。资料文件留在共享数据库，避免跨实例读写不一致。
CREATE TABLE heritage_category (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(80) NOT NULL UNIQUE, description VARCHAR(500) NOT NULL DEFAULT ''
);
CREATE TABLE heritage_directory (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, parent_id BIGINT NULL, name VARCHAR(80) NOT NULL UNIQUE,
 description VARCHAR(500) NOT NULL DEFAULT '', FOREIGN KEY(parent_id) REFERENCES heritage_directory(id)
);
CREATE TABLE heritage_archive (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(40) NOT NULL UNIQUE, name VARCHAR(120) NOT NULL,
 category_id BIGINT NOT NULL, district VARCHAR(40) NOT NULL, location VARCHAR(200) NOT NULL,
 level VARCHAR(40) NOT NULL, owner_unit VARCHAR(120) NOT NULL, ownership VARCHAR(40) NOT NULL,
 ownership_status VARCHAR(40) NOT NULL, area DECIMAL(14,2) NULL, description VARCHAR(2000) NOT NULL,
 creator_id BIGINT NOT NULL, version INT NOT NULL DEFAULT 1,
 updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), FOREIGN KEY(category_id) REFERENCES heritage_category(id),
 FOREIGN KEY(creator_id) REFERENCES sys_user(id), INDEX idx_archive_filter(category_id,district,level)
);
CREATE TABLE heritage_file (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(200) NOT NULL, size INT NOT NULL,
 content MEDIUMBLOB NOT NULL, creator_id BIGINT NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(creator_id) REFERENCES sys_user(id)
);
CREATE TABLE heritage_case (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, kind VARCHAR(20) NOT NULL, title VARCHAR(160) NOT NULL,
 description VARCHAR(2000) NOT NULL, category VARCHAR(80) NOT NULL DEFAULT '', severity VARCHAR(20) NOT NULL DEFAULT '',
 archive_id BIGINT NULL, old_owner VARCHAR(120) NOT NULL DEFAULT '', new_owner VARCHAR(120) NOT NULL DEFAULT '',
 directory_id BIGINT NULL, file_id BIGINT NULL UNIQUE, resource_id BIGINT NULL, creator_id BIGINT NOT NULL,
 status VARCHAR(30) NOT NULL, last_reviewer_id BIGINT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 FOREIGN KEY(archive_id) REFERENCES heritage_archive(id), FOREIGN KEY(directory_id) REFERENCES heritage_directory(id),
 FOREIGN KEY(file_id) REFERENCES heritage_file(id), FOREIGN KEY(resource_id) REFERENCES heritage_case(id),
 FOREIGN KEY(creator_id) REFERENCES sys_user(id), INDEX idx_case_queue(kind,status,created_at)
);
CREATE TABLE heritage_history (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, case_id BIGINT NOT NULL, actor_id BIGINT NOT NULL,
 action VARCHAR(40) NOT NULL, note VARCHAR(2000) NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 FOREIGN KEY(case_id) REFERENCES heritage_case(id), FOREIGN KEY(actor_id) REFERENCES sys_user(id)
);
CREATE TABLE heritage_message (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL, title VARCHAR(240) NOT NULL,
 is_read BOOLEAN NOT NULL DEFAULT FALSE, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 FOREIGN KEY(user_id) REFERENCES sys_user(id), INDEX idx_message_user(user_id,created_at)
);
CREATE TABLE heritage_guardian (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(80) NOT NULL, district VARCHAR(40) NOT NULL,
 unit VARCHAR(120) NOT NULL, site VARCHAR(160) NOT NULL, phone VARCHAR(30) NOT NULL DEFAULT ''
);
INSERT INTO sys_permission(code,name,kind) VALUES
 ('dashboard:read','工作台、消息与资源总览','MENU'),('archive:read','档案、分类与产权台账','MENU'),
 ('archive:write','新增及维护本人档案','BUTTON'),('archive:manage','维护全域档案','API'),
 ('category:manage','维护分类及目录','BUTTON'),('workflow:read','产权变更与隐患台账','MENU'),
 ('workflow:write','发起变更、上报及整改','BUTTON'),('workflow:review','复核权属与隐患处置','BUTTON'),
 ('resource:read','浏览资源、申请下载','MENU'),('resource:write','挂接数字资源','BUTTON'),
 ('resource:review','资源及下载审批','BUTTON'),('organization:read','组织架构与文保员','MENU'),
 ('organization:manage','维护文保员','BUTTON');
INSERT INTO sys_role_permission(role_id,permission_code)
 SELECT r.id,p.code FROM sys_role r CROSS JOIN sys_permission p
 WHERE p.code IN ('dashboard:read','archive:read','archive:write','archive:manage','category:manage',
 'workflow:read','workflow:write','workflow:review','resource:read','resource:write','resource:review','organization:read','organization:manage')
 AND (r.code IN ('ADMIN','MANAGER') OR (r.code IN ('VIEWER','EDITOR') AND p.code IN
 ('dashboard:read','archive:read','workflow:read','resource:read','organization:read'))
 OR (r.code='EDITOR' AND p.code IN ('archive:write','workflow:write','resource:write')));
INSERT INTO heritage_category(name,description) VALUES ('古建筑','历史建筑与建筑群'),('器物','可移动文物与民俗器具');
INSERT INTO heritage_directory(name,description) VALUES ('文献资料','档案整理、测绘与研究资料'),('影像记录','现场摄影与巡查记录');
