package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;

/**
 * 管理员全校成绩查询的只读投影：一条记录对应一条选课及其中间/最终成绩事实。
 */
public record AdminGradeBase(
        Long enrollmentId,
        Long studentId,
        String studentNo,
        String studentName,
        String majorName,
        String className,
        Long offeringId,
        String offeringCode,
        String offeringName,
        String courseCode,
        String courseName,
        BigDecimal credit,
        String category,
        Long semesterId,
        String semesterName,
        String teacherName,
        String offeringStatus,
        BigDecimal usualWeight,
        BigDecimal examWeight,
        BigDecimal usualScore,
        BigDecimal examScore,
        BigDecimal totalScore,
        BigDecimal gradePoint
) {
}
