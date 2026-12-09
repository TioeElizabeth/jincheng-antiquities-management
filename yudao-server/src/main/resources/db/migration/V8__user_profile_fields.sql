-- 对齐成熟后台的用户资料字段：姓名沿用 display_name，补充手机、邮箱、头像、性别、单位与备注。
ALTER TABLE sys_user
    ADD COLUMN phone VARCHAR(20) NOT NULL DEFAULT '',
    ADD COLUMN email VARCHAR(100) NOT NULL DEFAULT '',
    ADD COLUMN avatar MEDIUMTEXT NULL,
    ADD COLUMN sex VARCHAR(8) NOT NULL DEFAULT '未知',
    ADD COLUMN unit VARCHAR(120) NOT NULL DEFAULT '',
    ADD COLUMN remark VARCHAR(500) NOT NULL DEFAULT '';

-- 演示账号补充虚构联系方式；管理员可通过用户管理继续修改。
UPDATE sys_user SET phone='13900000000', email='admin@jincheng.gov.cn', sex='男', unit='市文物局', remark='系统管理员' WHERE username='admin';
UPDATE sys_user SET phone='13900000001', email='chentao@jincheng.gov.cn', sex='男', unit='市文物局文物科', remark='市文物科科长' WHERE username='city';
UPDATE sys_user SET phone='13900000002', email='guomin@jincheng.gov.cn', sex='女', unit='县文物局管理科', remark='县局管理科科长' WHERE username='county';
UPDATE sys_user SET phone='13900000003', email='wangjianguo@jincheng.gov.cn', sex='男', unit='北留镇文化站', remark='文化站站长' WHERE username='station';
UPDATE sys_user SET phone='13900000004', email='zhaoshouye@jincheng.gov.cn', sex='男', unit='皇城村文保组', remark='文保员' WHERE username='guardian';
