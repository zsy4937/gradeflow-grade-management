package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StudentGradeView(
        Long enrollmentId,
        String courseCode,
        String courseName,
        BigDecimal credit,
        String category,
        String teacherName,
        Long semesterId,
        String semesterName,
        BigDecimal usualScore,
        BigDecimal examScore,
        BigDecimal totalScore,
        BigDecimal gradePoint,
        String level,
        LocalDateTime updatedAt,
        GradeOutcome outcome
) {
}
