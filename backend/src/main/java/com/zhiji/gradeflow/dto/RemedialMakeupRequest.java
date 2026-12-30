package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** 补考只录考试成绩，不录平时分；成绩占课程总评的100%。 */
public record RemedialMakeupRequest(
        @NotNull(message = "请输入补考成绩")
        @DecimalMin(value = "0", message = "补考成绩须在0到100之间")
        @DecimalMax(value = "100", message = "补考成绩须在0到100之间")
        @Digits(integer = 3, fraction = 2, message = "补考成绩最多保留两位小数")
        BigDecimal score
) {
}
