package cn.jincheng.module.heritage.controller.admin.archive.vo;

/** 档案列表与导出共用的筛选条件。 */
public record ArchivePageReqVO(String keyword, Long categoryId, String level, String district) {}
