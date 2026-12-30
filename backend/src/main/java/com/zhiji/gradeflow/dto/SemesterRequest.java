package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record SemesterRequest(
        @NotBlank(message = "请输入学期名称") @Size(max = 40, message = "学期名称不能超过40个字符") String name,
        @NotNull(message = "请选择开始日期") LocalDate startDate,
        @NotNull(message = "请选择结束日期") LocalDate endDate,
        Boolean current
) {
    @AssertTrue(message = "结束日期必须晚于开始日期")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || endDate.isAfter(startDate);
    }
}
