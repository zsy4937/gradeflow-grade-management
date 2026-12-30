package com.zhiji.gradeflow.vo;

/**
 * 当前基础筛选条件下的全校概览。通过类指标只统计已发布教学班。
 */
public record AdminGradeSummary(
        long total,
        long gradedCount,
        long publishedCount,
        long regularPassedCount,
        long makeupPassedCount,
        long retakePassedCount,
        long makeupPendingCount,
        long retakeRequiredCount,
        long passedCount,
        long remedialPassedCount,
        long remedialOngoingCount
) {
}
