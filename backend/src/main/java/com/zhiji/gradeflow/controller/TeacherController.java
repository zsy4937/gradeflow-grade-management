package com.zhiji.gradeflow.controller;

import com.zhiji.gradeflow.common.ApiResponse;
import com.zhiji.gradeflow.dto.GradeUpdateRequest;
import com.zhiji.gradeflow.dto.GradeWeightRequest;
import com.zhiji.gradeflow.service.DashboardService;
import com.zhiji.gradeflow.service.GradeService;
import com.zhiji.gradeflow.vo.GradeRow;
import com.zhiji.gradeflow.vo.GradeSheet;
import com.zhiji.gradeflow.vo.OfferingRow;
import com.zhiji.gradeflow.vo.TeacherDashboard;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teacher")
public class TeacherController {
    private final DashboardService dashboardService;
    private final GradeService gradeService;

    public TeacherController(DashboardService dashboardService, GradeService gradeService) {
        this.dashboardService = dashboardService;
        this.gradeService = gradeService;
    }

    @GetMapping("/dashboard")
    public ApiResponse<TeacherDashboard> dashboard() {
        return ApiResponse.ok(dashboardService.teacher());
    }

    @GetMapping("/offerings")
    public ApiResponse<List<OfferingRow>> offerings() {
        return ApiResponse.ok(gradeService.offerings());
    }

    @GetMapping("/offerings/{id}/grades")
    public ApiResponse<GradeSheet> sheet(@PathVariable Long id) {
        return ApiResponse.ok(gradeService.sheet(id));
    }

    @PutMapping("/offerings/{id}/weights")
    public ApiResponse<GradeSheet> updateWeights(@PathVariable Long id, @Valid @RequestBody GradeWeightRequest request) {
        return ApiResponse.ok("考核比例已调整，成绩已重新核算", gradeService.updateWeights(id, request));
    }

    @PutMapping("/enrollments/{enrollmentId}/grade")
    public ApiResponse<GradeRow> saveGrade(@PathVariable Long enrollmentId, @Valid @RequestBody GradeUpdateRequest request) {
        return ApiResponse.ok("成绩已保存", gradeService.saveGrade(enrollmentId, request));
    }

    @PostMapping("/offerings/{id}/publish")
    public ApiResponse<Void> publish(@PathVariable Long id) {
        gradeService.publish(id);
        return ApiResponse.ok("成绩单已发布并锁定，学生现在可以查询成绩", null);
    }
}
