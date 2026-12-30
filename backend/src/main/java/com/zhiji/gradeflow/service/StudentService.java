package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.common.AuthContext;
import com.zhiji.gradeflow.common.BusinessException;
import com.zhiji.gradeflow.mapper.GradeAttemptMapper;
import com.zhiji.gradeflow.mapper.GradeMapper;
import com.zhiji.gradeflow.mapper.SemesterMapper;
import com.zhiji.gradeflow.mapper.StudentMapper;
import com.zhiji.gradeflow.vo.ProfileView;
import com.zhiji.gradeflow.vo.GradeOutcome;
import com.zhiji.gradeflow.vo.SemesterSummary;
import com.zhiji.gradeflow.vo.StudentDashboard;
import com.zhiji.gradeflow.vo.StudentGradeBase;
import com.zhiji.gradeflow.vo.StudentGradeView;
import com.zhiji.gradeflow.vo.StudentGradesResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Service
public class StudentService {
    private final GradeMapper gradeMapper;
    private final GradeAttemptMapper attemptMapper;
    private final StudentMapper studentMapper;
    private final SemesterMapper semesterMapper;
    private final AuthService authService;

    public StudentService(GradeMapper gradeMapper, GradeAttemptMapper attemptMapper, StudentMapper studentMapper,
                          SemesterMapper semesterMapper, AuthService authService) {
        this.gradeMapper = gradeMapper;
        this.attemptMapper = attemptMapper;
        this.studentMapper = studentMapper;
        this.semesterMapper = semesterMapper;
        this.authService = authService;
    }

    public StudentDashboard dashboard() {
        ProfileView profile = authService.currentProfile();
        if (!"STUDENT".equals(profile.role()) || profile.studentId() == null) {
            throw new BusinessException(403, "当前账号未关联学生档案，无法访问学生学业中心");
        }
        studentMapper.findById(profile.studentId());
        List<StudentGradeView> rows = enrich(gradeMapper.findPublishedByStudent(AuthContext.get().userId(), null));
        BigDecimal credits = sum(rows, StudentGradeView::credit);
        BigDecimal passedCredits = sum(rows.stream().filter(this::passed).toList(), StudentGradeView::credit);
        List<StudentGradeView> failed = rows.stream().filter(row -> !passed(row)).toList();
        List<StudentGradeView> recent = rows.stream().limit(6).toList();
        return new StudentDashboard(profile, weighted(rows, row -> row.outcome().effectiveGradePoint()),
                weighted(rows, row -> row.outcome().effectiveScore()),
                credits, passedCredits, rows.size(), failed.size(), semesterMapper.findCurrent(),
                summaries(rows), recent, failed);
    }

    public StudentGradesResponse grades(Long semesterId) {
        ProfileView profile = authService.currentProfile();
        if (!"STUDENT".equals(profile.role()) || profile.studentId() == null) {
            throw new BusinessException(403, "当前账号未关联学生档案，无法访问成绩查询");
        }
        return new StudentGradesResponse(enrich(gradeMapper.findPublishedByStudent(AuthContext.get().userId(), semesterId)),
                semesterMapper.findAll());
    }

    private List<SemesterSummary> summaries(List<StudentGradeView> rows) {
        Map<Long, List<StudentGradeView>> groups = new LinkedHashMap<>();
        for (StudentGradeView row : rows) {
            groups.computeIfAbsent(row.semesterId(), key -> new ArrayList<>()).add(row);
        }
        List<SemesterSummary> result = new ArrayList<>();
        for (List<StudentGradeView> group : groups.values()) {
            StudentGradeView first = group.get(0);
            result.add(new SemesterSummary(first.semesterId(), first.semesterName(),
                    weighted(group, row -> row.outcome().effectiveGradePoint()),
                    weighted(group, row -> row.outcome().effectiveScore()),
                    sum(group, StudentGradeView::credit), sum(group.stream().filter(this::passed).toList(), StudentGradeView::credit),
                    group.size()));
        }
        return result;
    }

    private boolean passed(StudentGradeView row) {
        return row.outcome() != null && Boolean.TRUE.equals(row.outcome().passed());
    }

    /** 为每条已发布初修记录附加最终状态：通过补考/重修后，以通过考试的实际成绩与绩点参与统计。 */
    private List<StudentGradeView> enrich(List<StudentGradeBase> rows) {
        List<StudentGradeView> result = new ArrayList<>();
        for (StudentGradeBase row : rows) {
            var attempts = row.enrollmentId() == null ? List.<com.zhiji.gradeflow.vo.GradeAttemptView>of()
                    : attemptMapper.findByEnrollmentId(row.enrollmentId());
            GradeOutcome outcome = RemedialPolicy.evaluate(row.totalScore(), row.gradePoint(), row.level(), attempts, true);
            result.add(new StudentGradeView(row.enrollmentId(), row.courseCode(), row.courseName(), row.credit(),
                    row.category(), row.teacherName(), row.semesterId(), row.semesterName(), row.usualScore(),
                    row.examScore(), row.totalScore(), row.gradePoint(), row.level(), row.updatedAt(), outcome));
        }
        return result;
    }

    private BigDecimal sum(List<StudentGradeView> rows, Function<StudentGradeView, BigDecimal> field) {
        BigDecimal sum = rows.stream().map(field).filter(value -> value != null).reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.setScale(1, RoundingMode.HALF_UP);
    }

    /** 用学分加权：均分/GPA = Σ(成绩或绩点 × 学分) ÷ Σ学分。 */
    private BigDecimal weighted(List<StudentGradeView> rows, Function<StudentGradeView, BigDecimal> field) {
        BigDecimal creditSum = BigDecimal.ZERO;
        BigDecimal weightedSum = BigDecimal.ZERO;
        for (StudentGradeView row : rows) {
            BigDecimal value = field.apply(row);
            if (row.credit() != null && value != null) {
                creditSum = creditSum.add(row.credit());
                weightedSum = weightedSum.add(value.multiply(row.credit()));
            }
        }
        if (creditSum.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return weightedSum.divide(creditSum, 2, RoundingMode.HALF_UP);
    }
}
