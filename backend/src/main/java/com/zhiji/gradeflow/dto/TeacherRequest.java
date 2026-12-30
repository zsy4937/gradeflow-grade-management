package com.zhiji.gradeflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TeacherRequest(
        @NotBlank(message = "请输入工号")
        @Pattern(regexp = "[A-Za-z0-9]{3,20}", message = "工号须为3-20位字母或数字") String teacherNo,
        @NotBlank(message = "请输入姓名") @Size(max = 40, message = "姓名不能超过40个字符") String name,
        @Size(max = 30, message = "职称不能超过30个字符") String title,
        @Size(max = 60, message = "院系不能超过60个字符") String department,
        @Size(max = 30, message = "手机号不能超过30个字符") String phone,
        @Email(message = "邮箱格式不正确") @Size(max = 100, message = "邮箱不能超过100个字符") String email,
        @Size(min = 8, max = 64, message = "密码长度须为8-64位") String password
) {
}
