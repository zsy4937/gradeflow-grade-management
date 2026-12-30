package com.zhiji.gradeflow.vo;

import java.time.LocalDateTime;

public record StudentRow(
        Long id,
        Long userId,
        String studentNo,
        String name,
        String gender,
        Long classId,
        String className,
        Long majorId,
        String majorName,
        Integer enrollmentYear,
        String phone,
        String email,
        String status,
        Boolean enabled,
        LocalDateTime createdAt
) {
}
