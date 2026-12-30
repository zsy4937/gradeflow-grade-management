package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OfferingRequest(
        @NotNull(message = "请选择课程") Long courseId,
        @NotNull(message = "请选择授课教师") Long teacherId,
        @NotNull(message = "请选择学期") Long semesterId,
        @NotEmpty(message = "请至少选择一个教学班") List<@NotNull(message = "教学班不能为空") Long> classIds
) {
}
