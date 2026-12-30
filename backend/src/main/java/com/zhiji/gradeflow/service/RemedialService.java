package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.common.AuthContext;
import com.zhiji.gradeflow.common.BusinessException;
import com.zhiji.gradeflow.dto.RemedialMakeupRequest;
import com.zhiji.gradeflow.dto.RemedialRetakeRequest;
import com.zhiji.gradeflow.entity.Enrollment;
import com.zhiji.gradeflow.entity.Grade;
import com.zhiji.gradeflow.entity.GradeAttempt;
import com.zhiji.gradeflow.entity.GradeAuditLog;
import com.zhiji.gradeflow.entity.Offering;
import com.zhiji.gradeflow.entity.Teacher;
import com.zhiji.gradeflow.mapper.AuditLogMapper;
import com.zhiji.gradeflow.mapper.EnrollmentMapper;
import com.zhiji.gradeflow.mapper.GradeAttemptMapper;
import com.zhiji.gradeflow.mapper.GradeMapper;
import com.zhiji.gradeflow.mapper.OfferingMapper;
import com.zhiji.gradeflow.mapper.TeacherMapper;
import com.zhiji.gradeflow.vo.GradeAttemptView;
import com.zhiji.gradeflow.vo.GradeOutcome;
import com.zhiji.gradeflow.vo.GradeRow;
import com.zhiji.gradeflow.vo.RemedialRow;
import com.zhiji.gradeflow.vo.RemedialSheet;
import com.zhiji.gradeflow.vo.RemedialStats;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 补考、重修的成绩录入与全链路留痕。
 * 初修 grades 行永久保留；每次补考/重修只追加 grade_attempt，不覆盖原始成绩或录入人。
 */
@Service
public class RemedialService {
    private final TeacherMapper teacherMapper;
    private final OfferingMapper offeringMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final GradeMapper gradeMapper;
    private final GradeAttemptMapper attemptMapper;
    private final AuditLogMapper auditLogMapper;

    public RemedialService(TeacherMapper teacherMapper, OfferingMapper offeringMapper, EnrollmentMapper enrollmentMapper,
                           GradeMapper gradeMapper, GradeAttemptMapper attemptMapper, AuditLogMapper auditLogMapper) {
        this.teacherMapper = teacherMapper;
        this.offeringMapper = offeringMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.gradeMapper = gradeMapper;
        this.attemptMapper = attemptMapper;
        this.auditLogMapper = auditLogMapper;
    }

    public RemedialSheet sheet(Long offeringId) {
        Teacher teacher = currentTeacher();
        Offering offering = offerOf(teacher, offeringId);
        if (!"PUBLISHED".equals(offering.status)) {
            throw new BusinessException("成绩单尚未发布，补考与重修仅在初修成绩发布后开放");
        }
        List<GradeRow> gradeRows = gradeMapper.findRowsByOfferingId(offering.id);
        Map<Long, List<GradeAttemptView>> grouped = new LinkedHashMap<>();
        for (GradeAttemptView attempt : attemptMapper.findByOfferingId(offering.id)) {
            grouped.computeIfAbsent(attempt.enrollmentId(), key -> new ArrayList<>()).add(attempt);
        }
        List<RemedialRow> rows = new ArrayList<>();
        int regularPassed = 0, makeupPending = 0, makeupPassed = 0, retakePending = 0, retakePassed = 0;
        for (GradeRow row : gradeRows) {
            List<GradeAttemptView> attempts = grouped.getOrDefault(row.enrollmentId(), List.of());
            GradeOutcome outcome = RemedialPolicy.evaluate(row, attempts, true);
            rows.add(new RemedialRow(row, outcome, attempts));
            switch (outcome.standing()) {
                case "REGULAR_PASSED" -> regularPassed++;
                case "MAKEUP_PENDING" -> makeupPending++;
                case "MAKEUP_PASSED" -> makeupPassed++;
                case "RETAKE_PASSED" -> retakePassed++;
                case "RETAKE_REQUIRED" -> retakePending++;
                default -> { }
            }
        }
        return new RemedialSheet(offeringMapper.findRowById(offering.id), rows,
                new RemedialStats(rows.size(), regularPassed, makeupPending, makeupPassed, retakePending, retakePassed));
    }

    /**
     * 登记补考成绩：仅初修不及格、尚未登记过补考的学生可录入。
     * 补考不读取也不填写平时成绩，按考试成绩的100%生成一位小数的补考总评。
     */
    @Transactional
    public GradeAttemptView recordMakeup(Long enrollmentId, RemedialMakeupRequest request) {
        Teacher teacher = currentTeacher();
        Enrollment enrollment = enrollment(enrollmentId);
        Offering offering = offerOf(teacher, enrollment.offeringId);
        Grade grade = requirePublishedRegularResult(offering, enrollmentId);
        if (RemedialPolicy.isPassed(grade.totalScore)) {
            throw new BusinessException("该课程初修总评已达到60分，无需补考");
        }
        List<GradeAttemptView> attempts = attemptMapper.findByEnrollmentId(enrollmentId);
        if (attempts.stream().anyMatch(a -> RemedialPolicy.MAKEUP.equals(a.attemptType()))) {
            throw new BusinessException("该学生的补考成绩已登记并锁定，请勿重复提交");
        }
        BigDecimal score;
        BigDecimal total;
        try {
            score = RemedialPolicy.requireScore(request.score(), "补考成绩");
            total = RemedialPolicy.makeupTotal(score);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ex.getMessage());
        }
        Long operatorId = AuthContext.get().userId();
        GradeAttempt attempt = new GradeAttempt();
        attempt.enrollmentId = enrollmentId;
        attempt.attemptType = RemedialPolicy.MAKEUP;
        attempt.attemptNo = 1;
        attempt.usualScore = null;
        attempt.examScore = score;
        attempt.usualWeight = BigDecimal.ZERO.setScale(2);
        attempt.examWeight = RemedialPolicy.HUNDRED.setScale(2);
        attempt.totalScore = total;
        attempt.gradePoint = GradePolicy.gradePoint(total);
        attempt.enteredBy = operatorId;
        attempt.createdAt = LocalDateTime.now().withNano(0);
        attemptMapper.insert(attempt);
        boolean passed = RemedialPolicy.isPassed(total);
        String reason = "补考不设平时分，考试成绩占100%：初修总评 " + compact(grade.totalScore)
                + " 分，补考成绩 " + compact(total) + " 分，"
                + (passed ? "补考通过。" : "补考未达到60分，须重修。");
        audit(grade.id, offering.id, "MAKEUP", grade.totalScore, total, reason, operatorId);
        return attemptMapper.findByEnrollmentId(enrollmentId).stream()
                .filter(a -> RemedialPolicy.MAKEUP.equals(a.attemptType()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(500, "补考成绩保存失败，请稍后重试"));
    }

    /**
     * 登记一次重修：必须先有不及格的补考记录；每次重修重新计算平时与期末，
     * 权重取自已发布教学班的锁定值并随成绩快照保存。未通过时可继续登记下一次重修。
     */
    @Transactional
    public GradeAttemptView recordRetake(Long enrollmentId, RemedialRetakeRequest request) {
        Teacher teacher = currentTeacher();
        Enrollment enrollment = enrollment(enrollmentId);
        Offering offering = offerOf(teacher, enrollment.offeringId);
        Grade grade = requirePublishedRegularResult(offering, enrollmentId);
        List<GradeAttemptView> attempts = attemptMapper.findByEnrollmentId(enrollmentId);
        GradeAttemptView makeup = attempts.stream()
                .filter(a -> RemedialPolicy.MAKEUP.equals(a.attemptType()))
                .findFirst().orElse(null);
        if (makeup == null) {
            throw new BusinessException("该学生尚未登记补考成绩，补考未通过后才能参加重修");
        }
        if (RemedialPolicy.isPassed(makeup.totalScore())) {
            throw new BusinessException("该学生的补考已通过，无需重修");
        }
        List<GradeAttemptView> retakes = attempts.stream()
                .filter(a -> RemedialPolicy.RETAKE.equals(a.attemptType()))
                .sorted(Comparator.comparingInt(GradeAttemptView::attemptNo)).toList();
        GradeAttemptView latest = retakes.isEmpty() ? null : retakes.get(retakes.size() - 1);
        if (latest != null && RemedialPolicy.isPassed(latest.totalScore())) {
            throw new BusinessException("该学生的重修已经通过，无需再次重修");
        }
        BigDecimal usual, exam, usualWeight, examWeight, total;
        try {
            usual = RemedialPolicy.requireScore(request.usualScore(), "重修平时成绩");
            exam = RemedialPolicy.requireScore(request.examScore(), "重修考试成绩");
            usualWeight = weightOr(offering.usualWeight, GradePolicy.DEFAULT_USUAL_WEIGHT);
            examWeight = weightOr(offering.examWeight, GradePolicy.DEFAULT_EXAM_WEIGHT);
            total = RemedialPolicy.retakeTotal(usual, exam, usualWeight, examWeight);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ex.getMessage());
        }
        int nextNo = latest == null ? 1 : latest.attemptNo() + 1;
        Long operatorId = AuthContext.get().userId();
        GradeAttempt attempt = new GradeAttempt();
        attempt.enrollmentId = enrollmentId;
        attempt.attemptType = RemedialPolicy.RETAKE;
        attempt.attemptNo = nextNo;
        attempt.usualScore = usual;
        attempt.examScore = exam;
        attempt.usualWeight = usualWeight.setScale(2);
        attempt.examWeight = examWeight.setScale(2);
        attempt.totalScore = total;
        attempt.gradePoint = GradePolicy.gradePoint(total);
        attempt.enteredBy = operatorId;
        attempt.createdAt = LocalDateTime.now().withNano(0);
        attemptMapper.insert(attempt);
        boolean passed = RemedialPolicy.isPassed(total);
        BigDecimal previous = latest == null ? makeup.totalScore() : latest.totalScore();
        String reason = "第" + nextNo + "次重修，按教学班比例平时" + compact(usualWeight) + "% / 期末"
                + compact(examWeight) + "%核算：平时 " + compact(usual) + " 分、期末 " + compact(exam)
                + " 分，总评 " + compact(total) + " 分，"
                + (passed ? "重修通过。" : "重修未达到60分，仍需继续重修。");
        audit(grade.id, offering.id, "RETAKE", previous, total, reason, operatorId);
        return attemptMapper.findByEnrollmentId(enrollmentId).stream()
                .filter(a -> RemedialPolicy.RETAKE.equals(a.attemptType()) && Integer.valueOf(nextNo).equals(a.attemptNo()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(500, "重修成绩保存失败，请稍后重试"));
    }

    private Grade requirePublishedRegularResult(Offering offering, Long enrollmentId) {
        if (!"PUBLISHED".equals(offering.status)) {
            throw new BusinessException("请先发布初修成绩单，再登记补考或重修成绩");
        }
        Grade grade = gradeMapper.findByEnrollmentId(enrollmentId);
        if (grade == null || grade.totalScore == null) {
            throw new BusinessException("该学生尚无已发布的初修总评，不能录入补考或重修成绩");
        }
        return grade;
    }

    private Enrollment enrollment(Long enrollmentId) {
        Enrollment enrollment = enrollmentMapper.findById(enrollmentId);
        if (enrollment == null) {
            throw new BusinessException(404, "选课记录不存在，可能学生已被调整，请刷新名单");
        }
        return enrollment;
    }

    private void audit(Long gradeId, Long offeringId, String action, BigDecimal oldScore, BigDecimal newScore,
                       String reason, Long operatorId) {
        GradeAuditLog log = new GradeAuditLog();
        log.gradeId = gradeId;
        log.offeringId = offeringId;
        log.action = action;
        log.oldScore = oldScore;
        log.newScore = newScore;
        log.reason = reason;
        log.operatorId = operatorId;
        auditLogMapper.insert(log);
    }

    private Teacher currentTeacher() {
        Teacher teacher = teacherMapper.findByUserId(AuthContext.get().userId());
        if (teacher == null) {
            throw new BusinessException(403, "当前账号未关联教师档案，无法执行教学操作");
        }
        return teacher;
    }

    private Offering offerOf(Teacher teacher, Long offeringId) {
        Offering offering = offeringMapper.findById(offeringId);
        if (offering == null) {
            throw new BusinessException(404, "教学班不存在或已被移除");
        }
        if (!teacher.id.equals(offering.teacherId)) {
            throw new BusinessException(403, "只能查看和录入本人负责的教学班的补考与重修成绩");
        }
        return offering;
    }

    private BigDecimal weightOr(BigDecimal value, BigDecimal fallback) {
        return value == null ? fallback : value;
    }

    private String compact(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
