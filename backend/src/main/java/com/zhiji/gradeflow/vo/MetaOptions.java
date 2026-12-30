package com.zhiji.gradeflow.vo;

import com.zhiji.gradeflow.entity.Semester;

import java.util.List;

public record MetaOptions(
        List<MajorRow> majors,
        List<ClassOption> classes,
        List<Semester> semesters,
        List<CourseRow> courses,
        List<TeacherRow> teachers,
        List<String> departments,
        List<String> categories
) {
}
