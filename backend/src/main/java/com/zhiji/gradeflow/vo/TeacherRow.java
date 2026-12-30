package com.zhiji.gradeflow.vo;

import java.time.LocalDateTime;

public record TeacherRow(
        Long id,
        Long userId,
        String teacherNo,
        String name,
        String title,
        String department,
        String phone,
        String email,
        String status,
        Boolean enabled,
        LocalDateTime createdAt
) {
}
