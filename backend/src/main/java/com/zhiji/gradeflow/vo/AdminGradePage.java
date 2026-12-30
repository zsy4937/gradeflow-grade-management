package com.zhiji.gradeflow.vo;

import java.util.List;

/**
 * 管理端成绩查询分页响应，统计口径为当前基础筛选下的全量结果，不受结果标签筛选影响。
 */
public record AdminGradePage(
        List<AdminGradeRow> items,
        long total,
        int page,
        int size,
        AdminGradeSummary summary
) {
}
