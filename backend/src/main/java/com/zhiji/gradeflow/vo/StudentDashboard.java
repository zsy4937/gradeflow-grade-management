package com.zhiji.gradeflow.vo;

import com.zhiji.gradeflow.entity.Semester;

import java.math.BigDecimal;
import java.util.List;

public record StudentDashboard(
        ProfileView profile,
        BigDecimal gpa,
        BigDecimal averageScore,
        BigDecimal totalCredits,
        BigDecimal earnedCredits,
        Integer publishedCourseCount,
        Integer failedCourseCount,
        Semester currentSemester,
        List<SemesterSummary> semesterSummaries,
        List<StudentGradeView> recentGrades,
        List<StudentGradeView> failedGrades
) {
}
