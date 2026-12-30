package com.zhiji.gradeflow.vo;

import com.zhiji.gradeflow.entity.Semester;

import java.util.List;

public record StudentGradesResponse(List<StudentGradeView> items, List<Semester> semesters) {
}
