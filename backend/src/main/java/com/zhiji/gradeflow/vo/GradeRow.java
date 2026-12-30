package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record GradeRow(
        Long enrollmentId,
        Long studentId,
        String studentNo,
        String studentName,
        Long classId,
        String className,
        Long gradeId,
        BigDecimal usualScore,
        BigDecimal examScore,
        BigDecimal totalScore,
        BigDecimal gradePoint,
        String level,
        LocalDateTime updatedAt
) {
}
