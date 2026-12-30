package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.vo.GradeAttemptView;
import com.zhiji.gradeflow.vo.GradeOutcome;
import com.zhiji.gradeflow.vo.GradeRow;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * 初修、补考、重修的状态规则集中定义。
 *
 * <p>初修总评低于60分进入补考；补考不设平时分，仅按考试成绩的100%计分。
 * 补考达到60分即通过；补考仍低于60分必须重修。重修重新完成平时与期末考核，
 * 按课程权重计算；重修未通过可继续参加下一次重修，直至通过。</p>
 *
 * <p>一旦补考或重修通过，学分与GPA采用该次通过的实际成绩（不额外封顶为60分）；
 * 在通过之前，有效成绩仍为初修不及格成绩，不能获得学分。</p>
 */
public final class RemedialPolicy {
    public static final BigDecimal PASS_LINE = new BigDecimal("60");
    public static final BigDecimal HUNDRED = new BigDecimal("100");
    public static final String MAKEUP = "MAKEUP";
    public static final String RETAKE = "RETAKE";

    private RemedialPolicy() {
    }

    public static GradeOutcome evaluate(GradeRow row, List<GradeAttemptView> allAttempts, boolean published) {
        if (row == null) {
            return new GradeOutcome("UNGRADED", "未录入", null, null, null, false);
        }
        return evaluate(row.totalScore(), row.gradePoint(), row.level(), allAttempts, published);
    }

    public static GradeOutcome evaluate(BigDecimal totalScore, BigDecimal gradePoint, String level,
                                        List<GradeAttemptView> allAttempts, boolean published) {
        if (totalScore == null) {
            return new GradeOutcome("UNGRADED", "未录入", null, null, null, false);
        }
        BigDecimal regular = totalScore;
        if (!published) {
            return new GradeOutcome("UNPUBLISHED", "成绩待发布", regular, gradePoint, level, false);
        }
        if (isPassed(regular)) {
            return new GradeOutcome("REGULAR_PASSED", "正常通过", regular, gradePoint, level, true);
        }

        List<GradeAttemptView> attempts = allAttempts == null ? List.of() : allAttempts;
        GradeAttemptView makeup = attempts.stream()
                .filter(a -> MAKEUP.equals(a.attemptType()))
                .findFirst().orElse(null);
        if (makeup == null) {
            return new GradeOutcome("MAKEUP_PENDING", "待补考", regular, gradePoint, level, false);
        }
        if (isPassed(makeup.totalScore())) {
            return effective("MAKEUP_PASSED", "补考通过", makeup);
        }

        GradeAttemptView latestRetake = attempts.stream()
                .filter(a -> RETAKE.equals(a.attemptType()))
                .max(Comparator.comparingInt(GradeAttemptView::attemptNo))
                .orElse(null);
        if (latestRetake == null) {
            return new GradeOutcome("RETAKE_REQUIRED", "待重修", regular, gradePoint, level, false);
        }
        if (isPassed(latestRetake.totalScore())) {
            return effective("RETAKE_PASSED", "重修通过", latestRetake);
        }
        return new GradeOutcome("RETAKE_REQUIRED", "待重修", regular, gradePoint, level, false);
    }

    private static GradeOutcome effective(String standing, String label, GradeAttemptView attempt) {
        return new GradeOutcome(standing, label, attempt.totalScore(), attempt.gradePoint(),
                GradePolicy.level(attempt.totalScore()), true);
    }

    public static boolean isPassed(BigDecimal score) {
        return score != null && score.compareTo(PASS_LINE) >= 0;
    }

    /**
     * 补考没有平时分：考试成绩的100%就是补考总评，不再做加权舍入。
     * 保留两位小数使 59.99 严格小于 60 并被判定为未通过，不能被四舍五入为60分。
     */
    public static BigDecimal makeupTotal(BigDecimal examScore) {
        return requireScore(examScore, "补考成绩");
    }

    public static BigDecimal retakeTotal(BigDecimal usualScore, BigDecimal examScore,
                                         BigDecimal usualWeight, BigDecimal examWeight) {
        GradePolicy.requireValidWeights(usualWeight, examWeight);
        return GradePolicy.total(requireScore(usualScore, "重修平时成绩"),
                requireScore(examScore, "重修考试成绩"), usualWeight, examWeight);
    }

    /** 参数校验独立于 Web 层，保证直接调用 Service 也无法绕过两位小数和0–100边界。 */
    public static BigDecimal requireScore(BigDecimal value, String label) {
        if (value == null) {
            throw new IllegalArgumentException(label + "不能为空");
        }
        BigDecimal normalized = value.stripTrailingZeros();
        if (normalized.scale() > 2) {
            throw new IllegalArgumentException(label + "最多保留两位小数");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException(label + "须在0到100之间");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }
}
