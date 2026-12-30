package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record StatusRequest(
        @NotBlank(message = "请选择状态")
        @Pattern(regexp = "ACTIVE|INACTIVE", message = "状态值不正确") String status
) {
}
