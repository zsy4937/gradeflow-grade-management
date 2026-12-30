package com.zhiji.gradeflow.vo;

import com.zhiji.gradeflow.entity.Semester;

import java.math.BigDecimal;
import java.util.List;

public record AdminDashboard(
        Long studentCount,
        Long teacherCount,
        Long majorCount,
        Long classCount,
        Long courseCount,
        Long offeringCount,
        Long publishedOfferingCount,
        Long pendingStudentCount,
        Long gradedCount,
        BigDecimal averageScore,
        BigDecimal passRate,
        Semester currentSemester,
        List<DistributionRow> distribution,
        List<MajorStatRow> majorStats,
        List<OfferingRow> recentOfferings,
        List<StudentRow> pendingStudents
) {
}
