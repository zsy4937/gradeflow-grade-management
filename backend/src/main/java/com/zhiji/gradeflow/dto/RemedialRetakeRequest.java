package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** 重修须重新完成平时与期末考核，按教学班已锁定的权重计算。 */
public record RemedialRetakeRequest(
        @NotNull(message = "请输入重修平时成绩")
        @DecimalMin(value = "0", message = "重修平时成绩须在0到100之间")
        @DecimalMax(value = "100", message = "重修平时成绩须在0到100之间")
        @Digits(integer = 3, fraction = 2, message = "重修平时成绩最多保留两位小数")
        BigDecimal usualScore,
        @NotNull(message = "请输入重修考试成绩")
        @DecimalMin(value = "0", message = "重修考试成绩须在0到100之间")
        @DecimalMax(value = "100", message = "重修考试成绩须在0到100之间")
        @Digits(integer = 3, fraction = 2, message = "重修考试成绩最多保留两位小数")
        BigDecimal examScore
) {
}
