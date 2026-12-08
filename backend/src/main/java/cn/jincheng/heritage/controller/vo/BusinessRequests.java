package cn.jincheng.heritage.controller.vo;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** 请求体仅接收入参字段。所有者、创建人、审批状态和审计时间由服务端确定。 */
public final class BusinessRequests {
  private BusinessRequests() {}

  public record ArchiveSave(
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
      @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 6)
          BigDecimal longitude,
      @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 2, fraction = 6) BigDecimal latitude,
      Boolean updateCoordinates) {}

  public record CatalogSave(
      @NotBlank @Size(max = 80) String name,
      @Size(max = 500) String description,
      @Positive Long parentId) {}

  public enum CaseKind {
    PROPERTY,
    HAZARD,
    RESOURCE,
    DOWNLOAD
  }

  public record CaseCreate(
      @NotNull CaseKind kind,
      @NotBlank @Size(max = 160) String title,
      @NotBlank @Size(max = 2000) String description,
      @Size(max = 80) String category,
      @Size(max = 20) String severity,
      @Positive Long archiveId,
      @Size(max = 120) String newOwner,
      @Positive Long directoryId,
      @Positive Long resourceId,
      @Positive Long fileId,
      @Size(max = 160) String part) {}

  public enum Action {
    APPROVE,
    REJECT,
    RECTIFY,
    RESUBMIT
  }

  public record CaseAction(
      @NotNull Action action,
      @NotBlank @Size(max = 2000) String note,
      @Size(max = 2000) String result,
      @Positive Long fileId) {}

  public record GuardianSave(
      @NotBlank @Size(max = 80) String name,
      @NotBlank @Size(max = 40) String district,
      @NotBlank @Size(max = 120) String unit,
      @NotBlank @Size(max = 160) String site,
      @Pattern(regexp = "[0-9 +()-]{0,30}") String phone) {}

  public static String text(String value) {
    return value == null ? "" : value.trim();
  }
}
