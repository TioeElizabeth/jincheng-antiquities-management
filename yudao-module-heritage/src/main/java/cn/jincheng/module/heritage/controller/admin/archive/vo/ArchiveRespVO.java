package cn.jincheng.module.heritage.controller.admin.archive.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 档案详情、列表和台账导出共用查询投影。 */
public record ArchiveRespVO(
    long id,
    String code,
    String name,
    long categoryId,
    String categoryName,
    String district,
    String location,
    String level,
    String ownerUnit,
    String ownership,
    String ownershipStatus,
    BigDecimal area,
    String description,
    long creatorId,
    int version,
    LocalDateTime updatedAt,
    BigDecimal longitude,
    BigDecimal latitude) {}
