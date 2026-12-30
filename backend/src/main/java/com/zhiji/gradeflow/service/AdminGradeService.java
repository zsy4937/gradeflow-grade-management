package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.common.BusinessException;
import com.zhiji.gradeflow.mapper.AdminGradeMapper;
import com.zhiji.gradeflow.mapper.GradeAttemptMapper;
import com.zhiji.gradeflow.vo.AdminGradeBase;
import com.zhiji.gradeflow.vo.AdminGradePage;
import com.zhiji.gradeflow.vo.AdminGradeRow;
import com.zhiji.gradeflow.vo.AdminGradeSummary;
import com.zhiji.gradeflow.vo.GradeAttemptView;
import com.zhiji.gradeflow.vo.GradeOutcome;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 管理端全校成绩只读查询。
 *
 * <p>管理员的查询范围覆盖所有学院、专业、班级和教学班，包括录入中的草稿与已发布成绩；
 * 不提供改分、登记补考/重修、发布或解锁入口。对已发布记录，通过状态复用
 * {@link RemedialPolicy}，确保“初修通过、待补考、补考通过、待重修、重修通过”
 * 以及有效成绩与教师端、学生端采用同一口径，不在管理端另写一套判定规则。</p>
 */
@Service
public class AdminGradeService {
    private static final Set<String> OFFERING_STATUSES = Set.of("DRAFT", "PUBLISHED");
    private static final Set<String> STANDINGS = Set.of(
            "UNPUBLISHED", "UNGRADED", "REGULAR_PASSED", "MAKEUP_PENDING",
            "MAKEUP_PASSED", "RETAKE_REQUIRED", "RETAKE_PASSED");

    private final AdminGradeMapper adminGradeMapper;
    private final GradeAttemptMapper attemptMapper;

    public AdminGradeService(AdminGradeMapper adminGradeMapper, GradeAttemptMapper attemptMapper) {
        this.adminGradeMapper = adminGradeMapper;
        this.attemptMapper = attemptMapper;
    }

    public AdminGradePage page(String keyword, Long semesterId, Long offeringId, String status,
                               String standing, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = clean(keyword);
        String offeringStatus = upper(status);
        if (offeringStatus != null && !OFFERING_STATUSES.contains(offeringStatus)) {
            throw new BusinessException("教学班状态筛选值无效");
        }
        String outcomeFilter = upper(standing);
        if (outcomeFilter != null && !STANDINGS.contains(outcomeFilter)) {
            throw new BusinessException("成绩结果筛选值无效");
        }

        // 一个学院的全校数据为教学演示规模；按当前筛选取出事实后在内存中统一推导状态并分页。
        // 这样补考/重修结论与教师端、学生端保持单一规则来源，也避免在 SQL 中重复实现状态机。
        List<AdminGradeBase> bases = adminGradeMapper.findRows(kw, semesterId, offeringId, offeringStatus);
        Map<Long, List<GradeAttemptView>> grouped = new LinkedHashMap<>();
        List<Long> ids = bases.stream().map(AdminGradeBase::enrollmentId).toList();
        if (!ids.isEmpty()) {
            for (GradeAttemptView attempt : attemptMapper.findByEnrollmentIds(ids)) {
                grouped.computeIfAbsent(attempt.enrollmentId(), key -> new ArrayList<>()).add(attempt);
            }
        }

        List<AdminGradeRow> allRows = new ArrayList<>(bases.size());
        long graded = 0, published = 0, regularPassed = 0, makeupPassed = 0, retakePassed = 0;
        long makeupPending = 0, retakeRequired = 0;
        for (AdminGradeBase base : bases) {
            List<GradeAttemptView> attempts = grouped.getOrDefault(base.enrollmentId(), List.of());
            boolean isPublished = "PUBLISHED".equals(base.offeringStatus());
            String initialLevel = GradePolicy.level(base.totalScore());
            GradeOutcome outcome = RemedialPolicy.evaluate(base.totalScore(), base.gradePoint(), initialLevel,
                    attempts, isPublished);
            AdminGradeRow row = new AdminGradeRow(base.enrollmentId(), base.studentId(), base.studentNo(),
                    base.studentName(), base.className(), base.majorName(),
                    base.offeringId(), base.offeringCode(), base.offeringName(),
                    base.courseCode(), base.courseName(), base.credit(), base.category(),
                    base.semesterId(), base.semesterName(), base.teacherName(), base.offeringStatus(),
                    base.usualWeight(), base.examWeight(), base.usualScore(), base.examScore(),
                    base.totalScore(), base.gradePoint(), initialLevel, outcome, attempts);
            allRows.add(row);
            if (base.totalScore() != null) graded++;
            if (isPublished) {
                published++;
                switch (outcome.standing()) {
                    case "REGULAR_PASSED" -> regularPassed++;
                    case "MAKEUP_PASSED" -> makeupPassed++;
                    case "RETAKE_PASSED" -> retakePassed++;
                    case "MAKEUP_PENDING" -> makeupPending++;
                    case "RETAKE_REQUIRED" -> retakeRequired++;
                    default -> { }
                }
            }
        }
        long passed = regularPassed + makeupPassed + retakePassed;
        long remedialPassed = makeupPassed + retakePassed;
        long remedialOngoing = makeupPending + retakeRequired;
        AdminGradeSummary summary = new AdminGradeSummary(allRows.size(), graded, published,
                regularPassed, makeupPassed, retakePassed, makeupPending, retakeRequired,
                passed, remedialPassed, remedialOngoing);

        List<AdminGradeRow> filtered = outcomeFilter == null ? allRows
                : allRows.stream().filter(row -> outcomeFilter.equals(row.outcome().standing())).toList();
        int from = (safePage - 1) * safeSize;
        if (from > filtered.size()) {
            from = filtered.size();
        }
        int to = Math.min(from + safeSize, filtered.size());
        return new AdminGradePage(new ArrayList<>(filtered.subList(from, to)), filtered.size(),
                safePage, safeSize, summary);
    }

    private String upper(String value) {
        String cleaned = clean(value);
        return cleaned == null ? null : cleaned.toUpperCase(Locale.ROOT);
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
