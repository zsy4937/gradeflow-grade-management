package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.common.AuthContext;
import com.zhiji.gradeflow.common.BusinessException;
import com.zhiji.gradeflow.entity.Semester;
import com.zhiji.gradeflow.entity.Teacher;
import com.zhiji.gradeflow.mapper.DashboardMapper;
import com.zhiji.gradeflow.mapper.OfferingMapper;
import com.zhiji.gradeflow.mapper.SemesterMapper;
import com.zhiji.gradeflow.mapper.StudentMapper;
import com.zhiji.gradeflow.mapper.TeacherMapper;
import com.zhiji.gradeflow.vo.AdminDashboard;
import com.zhiji.gradeflow.vo.DistributionRow;
import com.zhiji.gradeflow.vo.OfferingRow;
import com.zhiji.gradeflow.vo.TeacherDashboard;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {
    private static final List<String> BUCKETS = List.of("90-100", "80-89", "70-79", "60-69", "60分以下");
    private final DashboardMapper dashboardMapper;
    private final OfferingMapper offeringMapper;
    private final StudentMapper studentMapper;
    private final SemesterMapper semesterMapper;
    private final TeacherMapper teacherMapper;

    public DashboardService(DashboardMapper dashboardMapper, OfferingMapper offeringMapper, StudentMapper studentMapper,
                            SemesterMapper semesterMapper, TeacherMapper teacherMapper) {
        this.dashboardMapper = dashboardMapper;
        this.offeringMapper = offeringMapper;
        this.studentMapper = studentMapper;
        this.semesterMapper = semesterMapper;
        this.teacherMapper = teacherMapper;
    }

    public AdminDashboard admin() {
        List<DistributionRow> raw = dashboardMapper.publishedDistribution();
        Map<String, Long> counts = new HashMap<>();
        for (DistributionRow row : raw) {
            counts.put(row.label(), row.value());
        }
        List<DistributionRow> distribution = new ArrayList<>();
        long passed = 0;
        for (String label : BUCKETS) {
            long value = counts.getOrDefault(label, 0L);
            distribution.add(new DistributionRow(label, value));
            if (!"60分以下".equals(label)) {
                passed += value;
            }
        }
        long totalPublished = dashboardMapper.countPublishedGrades();
        BigDecimal average = dashboardMapper.publishedAverage();
        BigDecimal passRate = totalPublished == 0 ? null
                : BigDecimal.valueOf(passed * 100L).divide(BigDecimal.valueOf(totalPublished), 1, RoundingMode.HALF_UP);
        return new AdminDashboard(dashboardMapper.countStudents(), dashboardMapper.countTeachers(),
                dashboardMapper.countMajors(), dashboardMapper.countClasses(), dashboardMapper.countCourses(),
                dashboardMapper.countOfferings(), dashboardMapper.countPublishedOfferings(),
                dashboardMapper.countPendingStudents(), totalPublished, average, passRate,
                semesterMapper.findCurrent(), distribution, dashboardMapper.majorStats(),
                offeringMapper.findRows(null, null, null, null, 0, 5), studentMapper.findPending(5));
    }

    public TeacherDashboard teacher() {
        Teacher teacher = teacherMapper.findByUserId(AuthContext.get().userId());
        if (teacher == null) {
            throw new BusinessException(403, "当前账号未关联教师档案，无法访问教学工作台");
        }
        Semester current = semesterMapper.findCurrent();
        List<OfferingRow> currentOfferings = current == null ? List.of()
                : offeringMapper.findRows(null, current.id, teacher.id, null, 0, 100);
        int students = 0;
        int graded = 0;
        int published = 0;
        for (OfferingRow row : currentOfferings) {
            students += row.enrolledCount() == null ? 0 : row.enrolledCount();
            graded += row.gradedCount() == null ? 0 : row.gradedCount();
            if ("PUBLISHED".equals(row.status())) {
                published++;
            }
        }
        int total = (int) offeringMapper.countRows(null, null, teacher.id, null);
        return new TeacherDashboard(teacher.name, teacher.title, teacher.department, current,
                currentOfferings.size(), students, graded, students - graded, published, total, currentOfferings);
    }
}
