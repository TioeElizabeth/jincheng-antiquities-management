package cn.jincheng.module.heritage.controller.admin.archive.vo;

import java.math.BigDecimal;

/** 地图点位仅返回标注与权属摘要。 */
public record ArchivePointRespVO(
    long id,
    String code,
    String name,
    String level,
    String district,
    BigDecimal longitude,
    BigDecimal latitude,
    String ownerUnit,
    String ownershipStatus) {}
