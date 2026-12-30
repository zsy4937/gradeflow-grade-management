package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record GradeUpdateRequest(
        @NotNull(message = "请输入平时成绩")
        @DecimalMin(value = "0", message = "平时成绩须在0-100之间")
        @DecimalMax(value = "100", message = "平时成绩须在0-100之间")
        @Digits(integer = 3, fraction = 2, message = "平时成绩最多保留2位小数") BigDecimal usualScore,
        @NotNull(message = "请输入期末成绩")
        @DecimalMin(value = "0", message = "期末成绩须在0-100之间")
        @DecimalMax(value = "100", message = "期末成绩须在0-100之间")
        @Digits(integer = 3, fraction = 2, message = "期末成绩最多保留2位小数") BigDecimal examScore
) {
}
