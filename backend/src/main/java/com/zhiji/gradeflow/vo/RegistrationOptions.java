package com.zhiji.gradeflow.vo;

import java.util.List;

public record RegistrationOptions(List<MajorRow> majors, List<ClassOption> classes, int courseCount) {
}
