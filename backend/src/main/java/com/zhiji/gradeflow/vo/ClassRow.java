package com.zhiji.gradeflow.vo;

import java.time.LocalDateTime;

public record ClassRow(
        Long id,
        Long majorId,
        String majorName,
        String name,
        Integer gradeYear,
        Long studentCount,
        LocalDateTime createdAt
) {
}
