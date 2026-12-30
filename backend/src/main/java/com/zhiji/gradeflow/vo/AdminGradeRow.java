package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;
import java.util.List;

/**
 * 管理端只读成绩行：保留初修事实，同时给出由同一补救规则计算的当前有效结果。
 */
public record AdminGradeRow(
        Long enrollmentId,
        Long studentId,
        String studentNo,
        String studentName,
        String className,
        String majorName,
        Long offeringId,
        String offeringCode,
        String offeringName,
        String courseCode,
        String courseName,
        BigDecimal credit,
        String category,
        Long semesterId,
        String semesterName,
        String teacherName,
        String offeringStatus,
        BigDecimal usualWeight,
        BigDecimal examWeight,
        BigDecimal usualScore,
        BigDecimal examScore,
        BigDecimal totalScore,
        BigDecimal gradePoint,
        String level,
        GradeOutcome outcome,
        List<GradeAttemptView> attempts
) {
}
