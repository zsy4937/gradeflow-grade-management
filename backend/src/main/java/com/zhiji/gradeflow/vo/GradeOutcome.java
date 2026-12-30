package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;

/**
 * 对外的最终学业状态。original/raw 成绩仍在 StudentGradeView 或 GradeRow 中保留；
 * effectiveScore/effectiveGradePoint 是学分、平均分、GPA 实际采用的当前有效结果。
 */
public record GradeOutcome(
        String standing,
        String standingLabel,
        BigDecimal effectiveScore,
        BigDecimal effectiveGradePoint,
        String effectiveLevel,
        Boolean passed
) {
}
