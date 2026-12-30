package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;

public record SemesterSummary(
        Long semesterId,
        String semesterName,
        BigDecimal gpa,
        BigDecimal averageScore,
        BigDecimal credits,
        BigDecimal passedCredits,
        Integer courseCount
) {
}
