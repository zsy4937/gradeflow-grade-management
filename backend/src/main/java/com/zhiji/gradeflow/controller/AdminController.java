package com.zhiji.gradeflow.controller;

import com.zhiji.gradeflow.common.ApiResponse;
import com.zhiji.gradeflow.common.AuthContext;
import com.zhiji.gradeflow.common.PageResult;
import com.zhiji.gradeflow.dto.ClassRequest;
import com.zhiji.gradeflow.dto.CourseRequest;
import com.zhiji.gradeflow.dto.MajorRequest;
import com.zhiji.gradeflow.dto.OfferingRequest;
import com.zhiji.gradeflow.dto.SemesterRequest;
import com.zhiji.gradeflow.dto.StatusRequest;
import com.zhiji.gradeflow.dto.StudentRequest;
import com.zhiji.gradeflow.dto.TeacherRequest;
import com.zhiji.gradeflow.dto.UnlockRequest;
import com.zhiji.gradeflow.vo.AuditLogRow;
import com.zhiji.gradeflow.entity.Semester;
import com.zhiji.gradeflow.service.AcademicAdminService;
import com.zhiji.gradeflow.service.AdminGradeService;
import com.zhiji.gradeflow.service.DashboardService;
import com.zhiji.gradeflow.service.StudentAdminService;
import com.zhiji.gradeflow.service.TeacherAdminService;
import com.zhiji.gradeflow.vo.AdminDashboard;
import com.zhiji.gradeflow.vo.AdminGradePage;
import com.zhiji.gradeflow.vo.ClassRow;
import com.zhiji.gradeflow.vo.CourseRow;
import com.zhiji.gradeflow.vo.MajorRow;
import com.zhiji.gradeflow.vo.OfferingRow;
import com.zhiji.gradeflow.vo.StudentRow;
import com.zhiji.gradeflow.vo.TeacherRow;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final DashboardService dashboardService;
    private final StudentAdminService studentAdminService;
    private final TeacherAdminService teacherAdminService;
    private final AcademicAdminService academicAdminService;
    private final AdminGradeService adminGradeService;

    public AdminController(DashboardService dashboardService, StudentAdminService studentAdminService,
                           TeacherAdminService teacherAdminService, AcademicAdminService academicAdminService,
                           AdminGradeService adminGradeService) {
        this.dashboardService = dashboardService;
        this.studentAdminService = studentAdminService;
        this.teacherAdminService = teacherAdminService;
        this.academicAdminService = academicAdminService;
        this.adminGradeService = adminGradeService;
    }

    @GetMapping("/dashboard")
    public ApiResponse<AdminDashboard> dashboard() {
        return ApiResponse.ok(dashboardService.admin());
    }

    // ---------- 学生学籍 ----------
    @GetMapping("/students")
    public ApiResponse<PageResult<StudentRow>> students(@RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Long classId,
                                                        @RequestParam(required = false) String status,
                                                        @RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(studentAdminService.page(keyword, classId, status, page, size));
    }

    @PostMapping("/students")
    public ApiResponse<StudentRow> createStudent(@Valid @RequestBody StudentRequest request) {
        return ApiResponse.ok("学生已加入学籍库", studentAdminService.create(request));
    }

    @PutMapping("/students/{id}")
    public ApiResponse<StudentRow> updateStudent(@PathVariable Long id, @Valid @RequestBody StudentRequest request) {
        return ApiResponse.ok("学生档案已更新", studentAdminService.update(id, request));
    }

    @PatchMapping("/students/{id}/status")
    public ApiResponse<StudentRow> studentStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        StudentRow row = studentAdminService.updateStatus(id, request.status());
        return ApiResponse.ok("ACTIVE".equals(row.status()) ? "学生已恢复在籍状态" : "学生已设置为停用", row);
    }

    // ---------- 教师档案 ----------
    @GetMapping("/teachers")
    public ApiResponse<PageResult<TeacherRow>> teachers(@RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) String department,
                                                        @RequestParam(required = false) String status,
                                                        @RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(teacherAdminService.page(keyword, department, status, page, size));
    }

    @PostMapping("/teachers")
    public ApiResponse<TeacherRow> createTeacher(@Valid @RequestBody TeacherRequest request) {
        return ApiResponse.ok("教师账号已创建", teacherAdminService.create(request));
    }

    @PutMapping("/teachers/{id}")
    public ApiResponse<TeacherRow> updateTeacher(@PathVariable Long id, @Valid @RequestBody TeacherRequest request) {
        return ApiResponse.ok("教师档案已更新", teacherAdminService.update(id, request));
    }

    @PatchMapping("/teachers/{id}/status")
    public ApiResponse<TeacherRow> teacherStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        TeacherRow row = teacherAdminService.updateStatus(id, request.status());
        return ApiResponse.ok("ACTIVE".equals(row.status()) ? "教师已恢复启用" : "教师已停用", row);
    }

    // ---------- 专业 ----------
    @GetMapping("/majors")
    public ApiResponse<List<MajorRow>> majors(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(academicAdminService.listMajors(keyword));
    }

    @PostMapping("/majors")
    public ApiResponse<MajorRow> createMajor(@Valid @RequestBody MajorRequest request) {
        return ApiResponse.ok("专业已新增", academicAdminService.createMajor(request));
    }

    @PutMapping("/majors/{id}")
    public ApiResponse<MajorRow> updateMajor(@PathVariable Long id, @Valid @RequestBody MajorRequest request) {
        return ApiResponse.ok("专业信息已更新", academicAdminService.updateMajor(id, request));
    }

    @DeleteMapping("/majors/{id}")
    public ApiResponse<Void> deleteMajor(@PathVariable Long id) {
        academicAdminService.deleteMajor(id);
        return ApiResponse.ok("专业已删除", null);
    }

    // ---------- 班级 ----------
    @GetMapping("/classes")
    public ApiResponse<List<ClassRow>> classes(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Long majorId) {
        return ApiResponse.ok(academicAdminService.listClasses(keyword, majorId));
    }

    @PostMapping("/classes")
    public ApiResponse<ClassRow> createClass(@Valid @RequestBody ClassRequest request) {
        return ApiResponse.ok("班级已新增", academicAdminService.createClass(request));
    }

    @PutMapping("/classes/{id}")
    public ApiResponse<ClassRow> updateClass(@PathVariable Long id, @Valid @RequestBody ClassRequest request) {
        return ApiResponse.ok("班级信息已更新", academicAdminService.updateClass(id, request));
    }

    @DeleteMapping("/classes/{id}")
    public ApiResponse<Void> deleteClass(@PathVariable Long id) {
        academicAdminService.deleteClass(id);
        return ApiResponse.ok("班级已删除", null);
    }

    // ---------- 学期 ----------
    @GetMapping("/semesters")
    public ApiResponse<List<Semester>> semesters() {
        return ApiResponse.ok(academicAdminService.listSemesters());
    }

    @PostMapping("/semesters")
    public ApiResponse<Semester> createSemester(@Valid @RequestBody SemesterRequest request) {
        return ApiResponse.ok("学期已新增", academicAdminService.createSemester(request));
    }

    @PutMapping("/semesters/{id}")
    public ApiResponse<Semester> updateSemester(@PathVariable Long id, @Valid @RequestBody SemesterRequest request) {
        return ApiResponse.ok("学期信息已更新", academicAdminService.updateSemester(id, request));
    }

    @DeleteMapping("/semesters/{id}")
    public ApiResponse<Void> deleteSemester(@PathVariable Long id) {
        academicAdminService.deleteSemester(id);
        return ApiResponse.ok("学期已删除", null);
    }

    // ---------- 课程库 ----------
    @GetMapping("/courses")
    public ApiResponse<PageResult<CourseRow>> courses(@RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) String category,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(academicAdminService.pageCourses(keyword, category, page, size));
    }

    @PostMapping("/courses")
    public ApiResponse<CourseRow> createCourse(@Valid @RequestBody CourseRequest request) {
        return ApiResponse.ok("课程已入库", academicAdminService.createCourse(request));
    }

    @PutMapping("/courses/{id}")
    public ApiResponse<CourseRow> updateCourse(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        return ApiResponse.ok("课程信息已更新", academicAdminService.updateCourse(id, request));
    }

    @DeleteMapping("/courses/{id}")
    public ApiResponse<Void> deleteCourse(@PathVariable Long id) {
        academicAdminService.deleteCourse(id);
        return ApiResponse.ok("课程已删除", null);
    }

    // ---------- 教学班与成绩发布 ----------
    @GetMapping("/offerings")
    public ApiResponse<PageResult<OfferingRow>> offerings(@RequestParam(required = false) String keyword,
                                                          @RequestParam(required = false) Long semesterId,
                                                          @RequestParam(required = false) Long teacherId,
                                                          @RequestParam(required = false) String status,
                                                          @RequestParam(defaultValue = "1") int page,
                                                          @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(academicAdminService.pageOfferings(keyword, semesterId, teacherId, status, page, size));
    }

    @PostMapping("/offerings")
    public ApiResponse<OfferingRow> createOffering(@Valid @RequestBody OfferingRequest request) {
        return ApiResponse.ok("教学班已创建，并已同步在籍学生名单", academicAdminService.createOffering(request));
    }

    @PutMapping("/offerings/{id}")
    public ApiResponse<OfferingRow> updateOffering(@PathVariable Long id, @Valid @RequestBody OfferingRequest request) {
        return ApiResponse.ok("教学班已更新", academicAdminService.updateOffering(id, request));
    }

    @DeleteMapping("/offerings/{id}")
    public ApiResponse<Void> deleteOffering(@PathVariable Long id) {
        academicAdminService.deleteOffering(id);
        return ApiResponse.ok("教学班已删除", null);
    }

    @PostMapping("/offerings/{id}/unlock")
    public ApiResponse<Void> unlockOffering(@PathVariable Long id, @Valid @RequestBody UnlockRequest request) {
        academicAdminService.unlockOffering(id, request, AuthContext.get().username());
        return ApiResponse.ok("成绩单已解锁，教师修改后需重新发布", null);
    }

    @GetMapping("/audit-logs")
    public ApiResponse<PageResult<AuditLogRow>> auditLogs(@RequestParam(required = false) String keyword,
                                                          @RequestParam(required = false) String action,
                                                          @RequestParam(defaultValue = "1") int page,
                                                          @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(academicAdminService.pageAuditLogs(keyword, action, page, size));
    }

    // ---------- 全校成绩只读查询 ----------
    @GetMapping("/grades")
    public ApiResponse<AdminGradePage> grades(@RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Long semesterId,
                                               @RequestParam(required = false) Long offeringId,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) String standing,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "15") int size) {
        return ApiResponse.ok(adminGradeService.page(keyword, semesterId, offeringId, status,
                standing, page, size));
    }
}
