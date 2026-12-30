package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 初修成绩单查询的持久层投影；有效成绩与补考重修状态由业务层计算，避免MyBatis把VO中的计算字段当作数据库列。 */
public record StudentGradeBase(
        Long enrollmentId,
        String courseCode,
        String courseName,
        BigDecimal credit,
        String category,
        String teacherName,
        Long semesterId,
        String semesterName,
        BigDecimal usualScore,
        BigDecimal examScore,
        BigDecimal totalScore,
        BigDecimal gradePoint,
        String level,
        LocalDateTime updatedAt
) {
}
