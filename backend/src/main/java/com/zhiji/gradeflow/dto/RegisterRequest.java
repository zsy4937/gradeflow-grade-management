package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "请输入学号")
        @Pattern(regexp = "\\d{4,20}", message = "学号必须为4-20位数字") String studentNo,
        @NotBlank(message = "请输入姓名") @Size(max = 40, message = "姓名不能超过40个字符") String name,
        @NotBlank(message = "请选择性别") @Pattern(regexp = "男|女", message = "请选择性别") String gender,
        @NotNull(message = "请选择专业") Long majorId,
        @NotNull(message = "请选择班级") Long classId,
        @Size(max = 30, message = "手机号不能超过30个字符") String phone,
        @Email(message = "邮箱格式不正确") @Size(max = 100, message = "邮箱不能超过100个字符") String email,
        @NotBlank(message = "请设置登录密码")
        @Size(min = 8, max = 64, message = "密码长度须为8-64位") String password
) {
}
