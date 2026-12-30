package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.vo.DistributionRow;
import com.zhiji.gradeflow.vo.MajorStatRow;

import java.math.BigDecimal;
import java.util.List;

public interface DashboardMapper {
    long countStudents();

    long countTeachers();

    long countMajors();

    long countClasses();

    long countCourses();

    long countOfferings();

    long countPublishedOfferings();

    long countPendingStudents();

    long countPublishedGrades();

    BigDecimal publishedAverage();

    List<DistributionRow> publishedDistribution();

    List<MajorStatRow> majorStats();
}
