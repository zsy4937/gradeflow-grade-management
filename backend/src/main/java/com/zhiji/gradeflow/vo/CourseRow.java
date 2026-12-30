package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CourseRow(
        Long id,
        String code,
        String name,
        BigDecimal credit,
        Integer hours,
        String category,
        String department,
        String description,
        Long offeringCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
