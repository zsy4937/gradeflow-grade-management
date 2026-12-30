package com.zhiji.gradeflow.vo;

import java.time.LocalDateTime;

public record MajorRow(
        Long id,
        String code,
        String name,
        Integer durationYears,
        Long classCount,
        Long studentCount,
        LocalDateTime createdAt
) {
}
