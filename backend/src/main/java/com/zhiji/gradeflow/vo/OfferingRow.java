package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OfferingRow(
        Long id,
        String code,
        String name,
        Long courseId,
        String courseCode,
        String courseName,
        BigDecimal credit,
        String category,
        Long teacherId,
        String teacherName,
        Long semesterId,
        String semesterName,
        String status,
        BigDecimal usualWeight,
        BigDecimal examWeight,
        String classNames,
        Integer enrolledCount,
        Integer gradedCount,
        LocalDateTime updatedAt
) {
}
