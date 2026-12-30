package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.vo.GradeAttemptView;
import com.zhiji.gradeflow.vo.GradeOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemedialPolicyTest {
    private static final List<GradeAttemptView> NONE = List.of();

    private static GradeAttemptView attempt(String type, int no, String usual, String exam,
                                            String usualWeight, String examWeight) {
        BigDecimal total = "MAKEUP".equals(type)
                ? RemedialPolicy.makeupTotal(new BigDecimal(exam))
                : RemedialPolicy.retakeTotal(new BigDecimal(usual), new BigDecimal(exam),
                new BigDecimal(usualWeight), new BigDecimal(examWeight));
        BigDecimal point = RemedialPolicy.isPassed(total) ? GradePolicy.gradePoint(total) : new BigDecimal("0.00");
        return new GradeAttemptView((long) no, 1L, type, no,
                usual == null ? null : new BigDecimal(usual), new BigDecimal(exam),
                new BigDecimal(usualWeight), new BigDecimal(examWeight), total, point,
                GradePolicy.level(total), 11L, "陈思远", LocalDateTime.of(2026, 3, 6, 10, 0));
    }

    private static GradeOutcome regular(String score, List<GradeAttemptView> attempts) {
        BigDecimal total = new BigDecimal(score);
        return RemedialPolicy.evaluate(total, GradePolicy.gradePoint(total), GradePolicy.level(total), attempts, true);
    }

    @Test
    void markerAtSixtySeparatesRegularPassFromRemedial() {
        GradeOutcome pass = regular("60.0", NONE);
        assertEquals("REGULAR_PASSED", pass.standing());
        assertTrue(pass.passed());
        GradeOutcome fail = regular("59.9", NONE);
        assertEquals("MAKEUP_PENDING", fail.standing());
        assertFalse(fail.passed());
    }

    @Test
    void makeupUsesExamOnlyAndActualPassedResultCounts() {
        assertEquals(new BigDecimal("59.90"), RemedialPolicy.makeupTotal(new BigDecimal("59.9")));
        assertEquals(new BigDecimal("60.00"), RemedialPolicy.makeupTotal(new BigDecimal("60")));
        assertEquals(new BigDecimal("72.0"), GradePolicy.total(BigDecimal.ZERO, new BigDecimal("72"),
                BigDecimal.ZERO, new BigDecimal("100")));
        GradeOutcome outcome = regular("55.6", List.of(attempt("MAKEUP", 1, null, "72", "0", "100")));
        assertEquals("MAKEUP_PASSED", outcome.standing());
        assertEquals("补考通过", outcome.standingLabel());
        assertEquals(new BigDecimal("72.00"), outcome.effectiveScore());
        assertEquals(new BigDecimal("2.30"), outcome.effectiveGradePoint());
        assertEquals("中等", outcome.effectiveLevel());
        assertTrue(outcome.passed());
    }

    @Test
    void makeupScoreBelowSixtyIsNeverRoundedUpToPass() {
        BigDecimal score = new BigDecimal("59.99");
        assertEquals(new BigDecimal("59.99"), RemedialPolicy.makeupTotal(score));
        GradeOutcome outcome = regular("50.0", List.of(attempt("MAKEUP", 1, null, "59.99", "0", "100")));
        assertEquals("RETAKE_REQUIRED", outcome.standing());
        assertFalse(outcome.passed());
        GradeOutcome boundary = regular("50.0", List.of(attempt("MAKEUP", 1, null, "60.00", "0", "100")));
        assertEquals("MAKEUP_PASSED", boundary.standing());
        assertEquals(new BigDecimal("60.00"), boundary.effectiveScore());
        assertEquals(new BigDecimal("1.00"), boundary.effectiveGradePoint());
        assertTrue(boundary.passed());
    }

    @Test
    void failedMakeupRequiresRetakeAndKeepsZeroCredit() {
        GradeOutcome outcome = regular("49.8", List.of(attempt("MAKEUP", 1, null, "46", "0", "100")));
        assertEquals("RETAKE_REQUIRED", outcome.standing());
        assertEquals("待重修", outcome.standingLabel());
        assertEquals(new BigDecimal("49.8"), outcome.effectiveScore());
        assertEquals(new BigDecimal("0.00"), outcome.effectiveGradePoint());
        assertFalse(outcome.passed());
    }

    @Test
    void retakeRestoresUsualAndExamWithOfferingWeights() {
        assertEquals(new BigDecimal("64.4"), RemedialPolicy.retakeTotal(new BigDecimal("80"), new BigDecimal("54"),
                new BigDecimal("40"), new BigDecimal("60")));
        assertEquals(new BigDecimal("65.5"), RemedialPolicy.retakeTotal(new BigDecimal("100"), new BigDecimal("50"),
                new BigDecimal("31"), new BigDecimal("69")));
        List<GradeAttemptView> attempts = new ArrayList<>();
        attempts.add(attempt("MAKEUP", 1, null, "46", "0", "100"));
        attempts.add(attempt("RETAKE", 1, "80", "54", "40", "60"));
        GradeOutcome outcome = regular("49.8", attempts);
        assertEquals("RETAKE_PASSED", outcome.standing());
        assertEquals("重修通过", outcome.standingLabel());
        assertEquals(new BigDecimal("64.4"), outcome.effectiveScore());
        assertEquals(new BigDecimal("1.50"), outcome.effectiveGradePoint());
        assertEquals("及格", outcome.effectiveLevel());
        assertTrue(outcome.passed());
    }

    @Test
    void latestFailedRetakeStillRequiresAnotherRetake() {
        List<GradeAttemptView> attempts = List.of(
                attempt("MAKEUP", 1, null, "55", "0", "100"),
                attempt("RETAKE", 1, "50", "45", "40", "60"));
        GradeOutcome outcome = regular("57.0", attempts);
        assertEquals("RETAKE_REQUIRED", outcome.standing());
        assertEquals(new BigDecimal("57.0"), outcome.effectiveScore());
        assertEquals(new BigDecimal("0.00"), outcome.effectiveGradePoint());
        assertFalse(outcome.passed());
    }

    @Test
    void highestNumberedSuccessfulRetakeIsEffectiveWithoutCapAtSixty() {
        List<GradeAttemptView> attempts = List.of(
                attempt("MAKEUP", 1, null, "40", "0", "100"),
                attempt("RETAKE", 2, "90", "86", "40", "60"),
                attempt("RETAKE", 1, "50", "45", "40", "60"));
        // 即使查询结果未按顺序排列，也按 attemptNo 取最高一次重修，而非数组最后一项。
        GradeOutcome outcome = regular("57.0", attempts);
        assertEquals("RETAKE_PASSED", outcome.standing());
        assertEquals(new BigDecimal("87.6"), outcome.effectiveScore());
        assertEquals(new BigDecimal("3.70"), outcome.effectiveGradePoint());
        assertEquals("良好", outcome.effectiveLevel());
    }

    @Test
    void unpublishedOrMissingResultNeverTriggersRemedial() {
        BigDecimal total = new BigDecimal("45");
        GradeOutcome unpublished = RemedialPolicy.evaluate(total, BigDecimal.ZERO, GradePolicy.level(total),
                List.of(attempt("MAKEUP", 1, null, "70", "0", "100")), false);
        assertEquals("UNPUBLISHED", unpublished.standing());
        assertFalse(unpublished.passed());
        GradeOutcome ungraded = RemedialPolicy.evaluate((BigDecimal) null, null, null, NONE, true);
        assertEquals("UNGRADED", ungraded.standing());
        assertNull(ungraded.effectiveScore());
        assertFalse(ungraded.passed());
    }

    @ParameterizedTest
    @CsvSource({
            "-0.01", "100.01", "59.999", "88.123"
    })
    void outOfRangeOrOverPrecisionScoreIsRejected(String score) {
        assertThrows(IllegalArgumentException.class, () -> RemedialPolicy.requireScore(new BigDecimal(score), "成绩"));
    }

    @Test
    void nullAndInvalidRemedialInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> RemedialPolicy.requireScore(null, "成绩"));
        assertThrows(IllegalArgumentException.class, () -> RemedialPolicy.makeupTotal(null));
        assertThrows(IllegalArgumentException.class, () -> RemedialPolicy.retakeTotal(new BigDecimal("120"),
                new BigDecimal("60"), new BigDecimal("40"), new BigDecimal("60")));
        assertThrows(IllegalArgumentException.class, () -> RemedialPolicy.retakeTotal(new BigDecimal("80"),
                new BigDecimal("60"), new BigDecimal("30"), new BigDecimal("60")));
        assertEquals(new BigDecimal("100.00"), RemedialPolicy.requireScore(new BigDecimal("100"), "成绩"));
        assertEquals(new BigDecimal("0.00"), RemedialPolicy.requireScore(new BigDecimal("0.00"), "成绩"));
        assertEquals(new BigDecimal("59.95"), RemedialPolicy.requireScore(new BigDecimal("59.95"), "成绩"));
    }
}
