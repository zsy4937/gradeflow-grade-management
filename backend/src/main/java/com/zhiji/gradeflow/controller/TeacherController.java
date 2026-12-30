package com.zhiji.gradeflow.controller;

import com.zhiji.gradeflow.common.ApiResponse;
import com.zhiji.gradeflow.dto.GradeUpdateRequest;
import com.zhiji.gradeflow.dto.GradeWeightRequest;
import com.zhiji.gradeflow.dto.RemedialMakeupRequest;
import com.zhiji.gradeflow.dto.RemedialRetakeRequest;
import com.zhiji.gradeflow.service.DashboardService;
import com.zhiji.gradeflow.service.GradeService;
import com.zhiji.gradeflow.service.RemedialService;
import com.zhiji.gradeflow.service.RemedialPolicy;
import com.zhiji.gradeflow.vo.GradeAttemptView;
import com.zhiji.gradeflow.vo.GradeRow;
import com.zhiji.gradeflow.vo.GradeSheet;
import com.zhiji.gradeflow.vo.OfferingRow;
import com.zhiji.gradeflow.vo.RemedialSheet;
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
    private final RemedialService remedialService;

    public TeacherController(DashboardService dashboardService, GradeService gradeService,
                             RemedialService remedialService) {
        this.dashboardService = dashboardService;
        this.gradeService = gradeService;
        this.remedialService = remedialService;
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

    @GetMapping("/offerings/{id}/remedial")
    public ApiResponse<RemedialSheet> remedialSheet(@PathVariable Long id) {
        return ApiResponse.ok(remedialService.sheet(id));
    }

    @PostMapping("/enrollments/{enrollmentId}/makeup")
    public ApiResponse<GradeAttemptView> recordMakeup(@PathVariable Long enrollmentId,
                                                      @Valid @RequestBody RemedialMakeupRequest request) {
        GradeAttemptView saved = remedialService.recordMakeup(enrollmentId, request);
        return ApiResponse.ok(RemedialPolicy.isPassed(saved.totalScore())
                ? "补考成绩已登记，补考通过" : "补考成绩已登记，未达到60分，须参加重修", saved);
    }

    @PostMapping("/enrollments/{enrollmentId}/retake")
    public ApiResponse<GradeAttemptView> recordRetake(@PathVariable Long enrollmentId,
                                                      @Valid @RequestBody RemedialRetakeRequest request) {
        GradeAttemptView saved = remedialService.recordRetake(enrollmentId, request);
        return ApiResponse.ok(RemedialPolicy.isPassed(saved.totalScore())
                ? "重修成绩已登记，重修通过" : "重修成绩已登记，未达到60分，请继续参加下一次重修", saved);
    }
}
