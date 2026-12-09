-- 档案主数据与产权台账分离：档案保留名称、分类、级别、位置、坐标等；产权单独成表。
CREATE TABLE heritage_property (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    archive_id BIGINT NOT NULL UNIQUE,
    owner_unit VARCHAR(120) NOT NULL DEFAULT '',
    ownership VARCHAR(40) NOT NULL DEFAULT '集体',
    ownership_status VARCHAR(40) NOT NULL DEFAULT '权属清晰',
    area DECIMAL(14,2) NULL,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_property_archive FOREIGN KEY (archive_id) REFERENCES heritage_archive(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO heritage_property(archive_id,owner_unit,ownership,ownership_status,area)
 SELECT id,owner_unit,ownership,ownership_status,area FROM heritage_archive;

ALTER TABLE heritage_archive
    DROP COLUMN owner_unit,
    DROP COLUMN ownership,
    DROP COLUMN ownership_status,
    DROP COLUMN area;
