package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClassRequest(
        @NotNull(message = "请选择所属专业") Long majorId,
        @NotBlank(message = "请输入班级名称") @Size(max = 60, message = "班级名称不能超过60个字符") String name,
        @NotNull(message = "请输入年级") @Min(value = 2000, message = "年级不正确")
        @Max(value = 2100, message = "年级不正确") Integer gradeYear
) {
}
