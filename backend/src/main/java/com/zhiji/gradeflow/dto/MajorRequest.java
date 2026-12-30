package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MajorRequest(
        @NotBlank(message = "请输入专业代码")
        @Pattern(regexp = "[A-Za-z0-9-]{2,20}", message = "专业代码须为2-20位字母、数字或短横线") String code,
        @NotBlank(message = "请输入专业名称") @Size(max = 60, message = "专业名称不能超过60个字符") String name,
        @NotNull(message = "请输入学制") @Min(value = 2, message = "学制须在2-8年之间")
        @Max(value = 8, message = "学制须在2-8年之间") Integer durationYears
) {
}
