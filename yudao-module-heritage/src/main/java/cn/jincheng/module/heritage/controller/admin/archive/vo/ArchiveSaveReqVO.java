package cn.jincheng.module.heritage.controller.admin.archive.vo;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** 管理接口请求参数，业务归属与审计字段由服务端确定。 */
public record ArchiveSaveReqVO(
    @NotBlank @Size(max = 40) String code,
    @NotBlank @Size(max = 120) String name,
    @NotNull @Positive Long categoryId,
    @NotBlank @Size(max = 40) String district,
    @NotBlank @Size(max = 200) String location,
    @NotBlank @Size(max = 40) String level,
    @NotBlank @Size(max = 120) String ownerUnit,
    @NotBlank @Size(max = 40) String ownership,
    @NotBlank @Size(max = 40) String ownershipStatus,
    @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal area,
    @Size(max = 2000) String description,
    @Positive Integer version,
    @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 6) BigDecimal longitude,
    @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 2, fraction = 6) BigDecimal latitude,
    Boolean updateCoordinates) {
  public ArchiveSaveReqVO {
    code = cn.jincheng.module.heritage.util.RequestText.text(code);
    name = cn.jincheng.module.heritage.util.RequestText.text(name);
    district = cn.jincheng.module.heritage.util.RequestText.text(district);
    location = cn.jincheng.module.heritage.util.RequestText.text(location);
    level = cn.jincheng.module.heritage.util.RequestText.text(level);
    ownerUnit = cn.jincheng.module.heritage.util.RequestText.text(ownerUnit);
    ownership = cn.jincheng.module.heritage.util.RequestText.text(ownership);
    ownershipStatus = cn.jincheng.module.heritage.util.RequestText.text(ownershipStatus);
    description = cn.jincheng.module.heritage.util.RequestText.text(description);
  }
}
