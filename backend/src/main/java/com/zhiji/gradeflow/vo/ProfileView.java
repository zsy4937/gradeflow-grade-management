package com.zhiji.gradeflow.vo;

import java.time.LocalDateTime;

public record ProfileView(
        Long userId,
        Long studentId,
        Long teacherId,
        String username,
        String role,
        String realName,
        String gender,
        String studentNo,
        String teacherNo,
        String className,
        String majorName,
        Integer enrollmentYear,
        String title,
        String department,
        String phone,
        String email,
        Boolean mustChangePassword,
        LocalDateTime createdAt
) {
}
