package com.zhiji.gradeflow.controller;

import com.zhiji.gradeflow.common.ApiResponse;
import com.zhiji.gradeflow.service.StudentService;
import com.zhiji.gradeflow.vo.StudentDashboard;
import com.zhiji.gradeflow.vo.StudentGradesResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student")
public class StudentController {
    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/dashboard")
    public ApiResponse<StudentDashboard> dashboard() {
        return ApiResponse.ok(studentService.dashboard());
    }

    @GetMapping("/grades")
    public ApiResponse<StudentGradesResponse> grades(@RequestParam(required = false) Long semesterId) {
        return ApiResponse.ok(studentService.grades(semesterId));
    }
}
