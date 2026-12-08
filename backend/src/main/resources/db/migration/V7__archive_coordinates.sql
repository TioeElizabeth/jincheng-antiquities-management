-- WGS84 经纬度成对保存。未定位档案可正常参与其他业务。
ALTER TABLE heritage_archive
 ADD COLUMN longitude DECIMAL(9,6) NULL,
 ADD COLUMN latitude DECIMAL(8,6) NULL,
 ADD CONSTRAINT chk_archive_coordinates CHECK (
 (longitude IS NULL AND latitude IS NULL) OR
 (longitude IS NOT NULL AND latitude IS NOT NULL AND longitude BETWEEN -180 AND 180 AND latitude BETWEEN -90 AND 90)
 );
