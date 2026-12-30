package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * 调整某一教学班成绩考核比例的请求。两项均为百分数，例如 30 与 70 表示 3:7。
 * 两项之和必须等于 100，在业务层统一校验。
 */
public record GradeWeightRequest(
        @NotNull(message = "请输入平时成绩比例")
        @DecimalMin(value = "0", message = "平时成绩比例须在0到100之间")
        @DecimalMax(value = "100", message = "平时成绩比例须在0到100之间")
        @Digits(integer = 3, fraction = 2, message = "平时成绩比例最多保留两位小数")
        BigDecimal usualWeight,

        @NotNull(message = "请输入期末成绩比例")
        @DecimalMin(value = "0", message = "期末成绩比例须在0到100之间")
        @DecimalMax(value = "100", message = "期末成绩比例须在0到100之间")
        @Digits(integer = 3, fraction = 2, message = "期末成绩比例最多保留两位小数")
        BigDecimal examWeight
) {
}
