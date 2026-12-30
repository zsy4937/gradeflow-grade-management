package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.common.AuthContext;
import com.zhiji.gradeflow.common.BusinessException;
import com.zhiji.gradeflow.dto.GradeUpdateRequest;
import com.zhiji.gradeflow.dto.GradeWeightRequest;
import com.zhiji.gradeflow.entity.Enrollment;
import com.zhiji.gradeflow.entity.Grade;
import com.zhiji.gradeflow.entity.GradeAuditLog;
import com.zhiji.gradeflow.entity.Offering;
import com.zhiji.gradeflow.entity.Teacher;
import com.zhiji.gradeflow.mapper.AuditLogMapper;
import com.zhiji.gradeflow.mapper.EnrollmentMapper;
import com.zhiji.gradeflow.mapper.GradeMapper;
import com.zhiji.gradeflow.mapper.OfferingMapper;
import com.zhiji.gradeflow.mapper.TeacherMapper;
import com.zhiji.gradeflow.vo.AuditLogRow;
import com.zhiji.gradeflow.vo.DistributionRow;
import com.zhiji.gradeflow.vo.GradeRow;
import com.zhiji.gradeflow.vo.GradeSheet;
import com.zhiji.gradeflow.vo.GradeStats;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GradeService {
    private final EnrollmentMapper enrollmentMapper;
    private final GradeMapper gradeMapper;
    private final OfferingMapper offeringMapper;
    private final TeacherMapper teacherMapper;
    private final AuditLogMapper auditLogMapper;

    public GradeService(EnrollmentMapper enrollmentMapper, GradeMapper gradeMapper, OfferingMapper offeringMapper,
                        TeacherMapper teacherMapper, AuditLogMapper auditLogMapper) {
        this.enrollmentMapper = enrollmentMapper;
        this.gradeMapper = gradeMapper;
        this.offeringMapper = offeringMapper;
        this.teacherMapper = teacherMapper;
        this.auditLogMapper = auditLogMapper;
    }

    public GradeSheet sheet(Long offeringId) {
        Teacher teacher = currentTeacher();
        Offering offering = offerOf(teacher, offeringId);
        List<GradeRow> rows = gradeMapper.findRowsByOfferingId(offering.id);
        return new GradeSheet(offeringMapper.findRowById(offering.id), rows, stats(rows),
                auditLogMapper.findLogsByOfferingId(offering.id));
    }

    public List<com.zhiji.gradeflow.vo.OfferingRow> offerings() {
        Teacher teacher = currentTeacher();
        return offeringMapper.findRows(null, null, teacher.id, null, 0, 100);
    }

    @Transactional
    public GradeRow saveGrade(Long enrollmentId, GradeUpdateRequest request) {
        Teacher teacher = currentTeacher();
        Enrollment enrollment = enrollmentMapper.findById(enrollmentId);
        if (enrollment == null) {
            throw new BusinessException(404, "选课记录不存在，可能学生已被调整，请刷新名单");
        }
        Offering offering = offerOf(teacher, enrollment.offeringId);
        if ("PUBLISHED".equals(offering.status)) {
            throw new BusinessException("成绩单已发布并锁定，如需修改请联系教务管理员解锁");
        }
        BigDecimal usual = validScore(request.usualScore(), "平时成绩");
        BigDecimal exam = validScore(request.examScore(), "期末成绩");
        BigDecimal total = GradePolicy.total(usual, exam,
                weightOr(offering.usualWeight, GradePolicy.DEFAULT_USUAL_WEIGHT),
                weightOr(offering.examWeight, GradePolicy.DEFAULT_EXAM_WEIGHT));
        BigDecimal point = GradePolicy.gradePoint(total);
        Grade existing = gradeMapper.findByEnrollmentId(enrollmentId);
        Long operatorId = AuthContext.get().userId();
        if (existing == null) {
            Grade grade = new Grade();
            grade.enrollmentId = enrollmentId;
            grade.usualScore = usual;
            grade.examScore = exam;
            grade.totalScore = total;
            grade.gradePoint = point;
            grade.enteredBy = operatorId;
            gradeMapper.insert(grade);
        } else {
            boolean changed = !same(existing.usualScore, usual) || !same(existing.examScore, exam);
            BigDecimal oldTotal = existing.totalScore;
            existing.usualScore = usual;
            existing.examScore = exam;
            existing.totalScore = total;
            existing.gradePoint = point;
            existing.enteredBy = operatorId;
            gradeMapper.update(existing);
            if (changed) {
                audit(existing.id, offering.id, "UPDATE", oldTotal, total,
                        "教师修改成绩；原总评 " + (oldTotal == null ? "暂无" : oldTotal.toPlainString())
                                + "，新总评 " + total.toPlainString(),
                        operatorId);
            }
        }
        return gradeMapper.findRowByEnrollmentId(enrollmentId);
    }

    /**
     * 调整本教学班的考核比例，并在同一事务中按新比例重算所有已保存的原始成绩。
     * 只允许授课教师修改本人负责且尚未发布的教学班；原始分、录入人保持不变。
     */
    @Transactional
    public GradeSheet updateWeights(Long offeringId, GradeWeightRequest request) {
        Teacher teacher = currentTeacher();
        Offering offering = offerOf(teacher, offeringId);
        if ("PUBLISHED".equals(offering.status)) {
            throw new BusinessException("成绩单已发布并锁定，不能调整考核比例；如需调整请联系教务管理员解锁");
        }
        BigDecimal usualWeight;
        BigDecimal examWeight;
        try {
            GradePolicy.requireValidWeights(request.usualWeight(), request.examWeight());
            usualWeight = request.usualWeight().setScale(2, RoundingMode.UNNECESSARY);
            examWeight = request.examWeight().setScale(2, RoundingMode.UNNECESSARY);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ex.getMessage());
        }
        BigDecimal oldUsual = weightOr(offering.usualWeight, GradePolicy.DEFAULT_USUAL_WEIGHT);
        BigDecimal oldExam = weightOr(offering.examWeight, GradePolicy.DEFAULT_EXAM_WEIGHT);
        if (oldUsual.compareTo(usualWeight) == 0 && oldExam.compareTo(examWeight) == 0) {
            return sheet(offering.id);
        }
        if (offeringMapper.updateWeights(offering.id, usualWeight, examWeight) == 0) {
            throw new BusinessException("教学班状态已变化，请刷新成绩单后重试");
        }
        List<GradeRow> rows = gradeMapper.findRowsByOfferingId(offering.id);
        int savedCount = 0;
        int changedCount = 0;
        for (GradeRow row : rows) {
            if (row.gradeId() == null || row.usualScore() == null || row.examScore() == null) {
                continue;
            }
            savedCount++;
            BigDecimal total = GradePolicy.total(row.usualScore(), row.examScore(), usualWeight, examWeight);
            BigDecimal point = GradePolicy.gradePoint(total);
            if (!same(row.totalScore(), total) || !same(row.gradePoint(), point)) {
                Grade computed = new Grade();
                computed.id = row.gradeId();
                computed.totalScore = total;
                computed.gradePoint = point;
                gradeMapper.updateComputed(computed);
                changedCount++;
            }
        }
        String reason = "考核比例由 平时" + compact(oldUsual) + "% / 期末" + compact(oldExam)
                + "% 调整为 平时" + compact(usualWeight) + "% / 期末" + compact(examWeight)
                + "%；已按新比例重新核算 " + savedCount + " 份成绩，其中 " + changedCount + " 份总评或绩点变化。";
        audit(null, offering.id, "WEIGHT", null, null, reason, AuthContext.get().userId());
        return sheet(offering.id);
    }

    @Transactional
    public void publish(Long offeringId) {
        Teacher teacher = currentTeacher();
        Offering offering = offerOf(teacher, offeringId);
        if ("PUBLISHED".equals(offering.status)) {
            throw new BusinessException("该教学班成绩单已发布，请勿重复操作");
        }
        List<GradeRow> rows = gradeMapper.findRowsByOfferingId(offering.id);
        if (rows.isEmpty()) {
            throw new BusinessException("该教学班暂无选课学生，无法发布成绩单");
        }
        long missing = rows.stream().filter(row -> row.gradeId() == null || row.totalScore() == null).count();
        if (missing > 0) {
            throw new BusinessException("还有 " + missing + " 名学生的成绩未录入，请完成全部成绩后再发布");
        }
        offeringMapper.updateStatus(offering.id, "PUBLISHED");
        audit(null, offering.id, "PUBLISH", null, null, "教师发布成绩单，共 " + rows.size() + " 名学生",
                AuthContext.get().userId());
    }

    private GradeStats stats(List<GradeRow> rows) {
        int total = rows.size();
        List<GradeRow> graded = rows.stream().filter(row -> row.totalScore() != null).toList();
        int gradedCount = graded.size();
        BigDecimal average = null;
        BigDecimal highest = null;
        BigDecimal lowest = null;
        BigDecimal passRate = null;
        Map<String, Long> bucket = new LinkedHashMap<>();
        for (String label : List.of("优秀", "良好", "中等", "及格", "不及格")) {
            bucket.put(label, 0L);
        }
        if (!graded.isEmpty()) {
            BigDecimal sum = BigDecimal.ZERO;
            int passed = 0;
            for (GradeRow row : graded) {
                BigDecimal score = row.totalScore();
                sum = sum.add(score);
                highest = highest == null || score.compareTo(highest) > 0 ? score : highest;
                lowest = lowest == null || score.compareTo(lowest) < 0 ? score : lowest;
                if (score.compareTo(new BigDecimal("60")) >= 0) {
                    passed++;
                }
                String level = GradePolicy.level(score);
                bucket.put(level, bucket.get(level) + 1);
            }
            average = sum.divide(BigDecimal.valueOf(gradedCount), 2, RoundingMode.HALF_UP);
            passRate = BigDecimal.valueOf(passed * 100L).divide(BigDecimal.valueOf(gradedCount), 1, RoundingMode.HALF_UP);
        }
        List<DistributionRow> distribution = new ArrayList<>();
        bucket.forEach((label, value) -> distribution.add(new DistributionRow(label, value)));
        return new GradeStats(total, gradedCount, total - gradedCount, average, highest, lowest, passRate, distribution);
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

    private BigDecimal validScore(BigDecimal value, String label) {
        if (value == null) {
            throw new BusinessException(label + "不能为空");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(new BigDecimal("100")) > 0) {
            throw new BusinessException(label + "须在0-100分之间");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new BusinessException(label + "最多保留两位小数");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    private boolean same(BigDecimal left, BigDecimal right) {
        return left != null && right != null && left.compareTo(right) == 0;
    }

    private BigDecimal weightOr(BigDecimal value, BigDecimal fallback) {
        return value == null ? fallback : value;
    }

    private String compact(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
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
            throw new BusinessException(403, "只能查看和录入本人负责的教学班成绩");
        }
        return offering;
    }
}
