package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UnlockRequest(
        @NotBlank(message = "请填写解锁原因")
        @Size(min = 2, max = 200, message = "解锁原因须为2-200个字符") String reason
) {
}
