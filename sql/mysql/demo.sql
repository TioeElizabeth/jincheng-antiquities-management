-- 仅用于演示库。全部业务名称、描述、联系人与附件均为本项目虚构。
-- 管理员初始化后，在同一连接中执行整份脚本；再次执行不会重复插入或覆盖编辑。
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS heritage_demo_import (
  batch VARCHAR(40) PRIMARY KEY, importer_id BIGINT NOT NULL, imported_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY(importer_id) REFERENCES sys_user(id)
);
START TRANSACTION;
SET @admin = (SELECT MIN(u.id) FROM sys_user u JOIN sys_role r ON r.id=u.role_id WHERE r.code='ADMIN' AND u.enabled=1);
INSERT INTO heritage_demo_import(batch,importer_id) VALUES ('sample-2026-v1',@admin)
 ON DUPLICATE KEY UPDATE batch=heritage_demo_import.batch;
-- 利用批次内的独立完成标记，即使客户端采用 FOUND_ROWS 也能安全重复初始化。
SET @seed = NOT EXISTS (SELECT 1 FROM heritage_demo_import WHERE batch='sample-2026-v1-complete');
SET @cat = (SELECT MIN(id) FROM heritage_category);
SET @dir = (SELECT MIN(id) FROM heritage_directory);
INSERT INTO heritage_archive(code,name,category_id,district,location,level,description,creator_id)
 SELECT s.code,s.name,@cat,s.district,s.location,s.level,'教学用虚构档案，供检索与授权流程演练。',@admin
 FROM (
 SELECT 'DEMO-JC-001' code,'演示 · 松风院' name,'阳城县' district,'北街演示片区' location,'县级' level,680.00 area
 UNION ALL SELECT 'DEMO-JC-002','演示 · 栖霞书舍','高平市','东街演示片区','市级',430.25
 UNION ALL SELECT 'DEMO-JC-003','演示 · 云岫旧坊','沁水县','河畔演示片区','省级',1250.00
 UNION ALL SELECT 'DEMO-JC-004','演示 · 望山戏台','陵川县','山前演示片区','县级',310.00
 UNION ALL SELECT 'DEMO-JC-005','演示 · 南巷宅院','泽州县','南巷演示片区','市级',795.50
 UNION ALL SELECT 'DEMO-JC-006','演示 · 清溪门楼','城区','西街演示片区','未定级',142.00
 ) s WHERE @seed;
INSERT INTO heritage_property(archive_id,owner_unit,ownership,ownership_status,area)
 SELECT a.id,'演示文保服务站','集体','权属清晰',
   CASE a.code WHEN 'DEMO-JC-001' THEN 680.00 WHEN 'DEMO-JC-002' THEN 430.25
     WHEN 'DEMO-JC-003' THEN 1250.00 WHEN 'DEMO-JC-004' THEN 310.00
     WHEN 'DEMO-JC-005' THEN 795.50 WHEN 'DEMO-JC-006' THEN 142.00 END
 FROM heritage_archive a WHERE a.code IN ('DEMO-JC-001','DEMO-JC-002','DEMO-JC-003',
   'DEMO-JC-004','DEMO-JC-005','DEMO-JC-006') AND @seed
 ON DUPLICATE KEY UPDATE owner_unit=VALUES(owner_unit),ownership=VALUES(ownership),
   ownership_status=VALUES(ownership_status),area=VALUES(area);
-- 仅定位以上六份虚构档案，坐标为教学演示位置。
UPDATE heritage_archive a JOIN (
 SELECT 'DEMO-JC-001' code,112.462 longitude,35.485 latitude
 UNION ALL SELECT 'DEMO-JC-002',112.918,35.804
 UNION ALL SELECT 'DEMO-JC-003',112.185,35.690
 UNION ALL SELECT 'DEMO-JC-004',113.278,35.760
 UNION ALL SELECT 'DEMO-JC-005',112.766,35.553
 UNION ALL SELECT 'DEMO-JC-006',112.852,35.500
) s ON a.code=s.code SET a.longitude=s.longitude,a.latitude=s.latitude WHERE @seed;
SET @site = (SELECT id FROM heritage_archive WHERE code='DEMO-JC-001');
SET @caption = '演示资料：松风院数字化采集字段说明。本文件为虚构练习内容。';
INSERT INTO heritage_file(name,size,content,creator_id)
 SELECT '演示-采集说明.txt',OCTET_LENGTH(@caption),@caption,@admin WHERE @seed;
SET @file = LAST_INSERT_ID();
INSERT INTO heritage_case(kind,title,description,category,directory_id,file_id,creator_id,status)
 SELECT 'RESOURCE','演示 · 松风院采集说明','虚构采集项目的原始文字说明，可用于下载申请演练。','文档',@dir,@file,@admin,'已上架' WHERE @seed;
INSERT INTO heritage_case(kind,title,description,category,severity,archive_id,creator_id,status)
 SELECT 'HAZARD','演示 · 雨棚排水复查','模拟巡查发现落水口积叶，待核实。','环境风险','三级',@site,@admin,'待初审' WHERE @seed;
INSERT INTO heritage_guardian(name,district,unit,site,phone)
 SELECT '演示巡查员甲','阳城县','模拟文化保护站','演示 · 松风院','' WHERE @seed;
INSERT INTO heritage_message(user_id,title)
 SELECT @admin,'演示数据已就绪，可从松风院档案开始体验' WHERE @seed;
INSERT INTO sys_audit(username,action,target)
 SELECT username,'导入演示数据','演示批次 sample-2026-v1' FROM sys_user WHERE id=@admin AND @seed;
INSERT INTO heritage_demo_import(batch,importer_id) SELECT 'sample-2026-v1-complete',@admin WHERE @seed;
-- 模型有独立批次标记，兼容已导入早期文字演示的数据库。
INSERT INTO heritage_demo_import(batch,importer_id) VALUES ('courtyard-model-v1',@admin)
 ON DUPLICATE KEY UPDATE batch=heritage_demo_import.batch;
SET @new_model=NOT EXISTS (SELECT 1 FROM heritage_demo_import WHERE batch='courtyard-model-v1-complete');
INSERT INTO heritage_file(name,size,content,creator_id)
 SELECT 'courtyard.glb',OCTET_LENGTH(@courtyard_glb),@courtyard_glb,@admin WHERE @new_model;
SET @model_file=LAST_INSERT_ID();
INSERT INTO heritage_case(kind,title,description,category,directory_id,file_id,creator_id,status)
 SELECT 'RESOURCE','演示 · 松风院三维模型','本项目原创院落示意，可用于验证 GLB 文件的申请、授权与下载。','三维模型',@dir,@model_file,@admin,'已上架' WHERE @new_model;
INSERT INTO heritage_demo_import(batch,importer_id) SELECT 'courtyard-model-v1-complete',@admin WHERE @new_model;
COMMIT;
