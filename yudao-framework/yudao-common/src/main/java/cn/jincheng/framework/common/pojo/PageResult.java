package cn.jincheng.framework.common.pojo;

import java.util.List;

/** 分页数据，总数与当前查询使用同一筛选条件。 */
public record PageResult<T>(List<T> list, long total) {}
