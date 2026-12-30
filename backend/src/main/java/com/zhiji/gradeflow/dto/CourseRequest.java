package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CourseRequest(
        @NotBlank(message = "请输入课程代码")
        @Pattern(regexp = "[A-Za-z0-9-]{2,20}", message = "课程代码须为2-20位字母、数字或短横线") String code,
        @NotBlank(message = "请输入课程名称") @Size(max = 80, message = "课程名称不能超过80个字符") String name,
        @NotNull(message = "请输入学分") @DecimalMin(value = "0.5", message = "学分须在0.5-20之间")
        @DecimalMax(value = "20", message = "学分须在0.5-20之间") @Digits(integer = 2, fraction = 1, message = "学分最多保留1位小数") BigDecimal credit,
        @NotNull(message = "请输入学时") @Min(value = 8, message = "学时应为8-300的整数")
        @Max(value = 300, message = "学时应为8-300的整数") Integer hours,
        @NotBlank(message = "请选择课程类别")
        @Pattern(regexp = "公共必修|公共选修|专业必修|专业选修|实践教学", message = "课程类别不正确") String category,
        @NotBlank(message = "请输入开课院系") @Size(max = 60, message = "开课院系不能超过60个字符") String department,
        @Size(max = 500, message = "课程简介不能超过500个字符") String description
) {
}
