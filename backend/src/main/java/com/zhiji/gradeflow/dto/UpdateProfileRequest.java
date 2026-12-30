package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "请输入姓名") @Size(max = 40, message = "姓名不能超过40个字符") String realName,
        @Size(max = 30, message = "手机号不能超过30个字符") String phone,
        @Email(message = "邮箱格式不正确") @Size(max = 100, message = "邮箱不能超过100个字符") String email
) {
}
