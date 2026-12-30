package com.zhiji.gradeflow.vo;

import com.zhiji.gradeflow.entity.Semester;

import java.util.List;

public record TeacherDashboard(
        String teacherName,
        String title,
        String department,
        Semester currentSemester,
        Integer offeringCount,
        Integer studentCount,
        Integer gradedCount,
        Integer pendingGradeCount,
        Integer publishedCount,
        Integer totalOfferingCount,
        List<OfferingRow> currentOfferings
) {
}
