package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record GradeAttemptView(
        Long id,
        Long enrollmentId,
        String attemptType,
        Integer attemptNo,
        BigDecimal usualScore,
        BigDecimal examScore,
        BigDecimal usualWeight,
        BigDecimal examWeight,
        BigDecimal totalScore,
        BigDecimal gradePoint,
        String level,
        Long enteredBy,
        String operatorName,
        LocalDateTime createdAt
) {
}
