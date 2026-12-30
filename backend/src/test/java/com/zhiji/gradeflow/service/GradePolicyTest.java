package com.zhiji.gradeflow.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GradePolicyTest {

    @Test
    void defaultWeightsAreFortyAndSixtyPercent() {
        assertEquals(0, GradePolicy.DEFAULT_USUAL_WEIGHT.compareTo(new BigDecimal("40")));
        assertEquals(0, GradePolicy.DEFAULT_EXAM_WEIGHT.compareTo(new BigDecimal("60")));
        assertEquals(0, GradePolicy.DEFAULT_USUAL_WEIGHT.add(GradePolicy.DEFAULT_EXAM_WEIGHT)
                .compareTo(GradePolicy.HUNDRED));
    }

    @ParameterizedTest
    @CsvSource({
            "0, 0, 0.0",
            "100, 100, 100.0",
            "85, 92, 89.2",
            "60, 60, 60.0",
            "84.5, 84.75, 84.7",
            "59.5, 59.8, 59.7"
    })
    void totalUsesWeightedSumAndHalfUpToOneDecimal(String usual, String exam, String expected) {
        BigDecimal actual = GradePolicy.total(new BigDecimal(usual), new BigDecimal(exam));
        assertEquals(1, actual.scale());
        assertEquals(new BigDecimal(expected), actual);
    }

    @ParameterizedTest
    @CsvSource({
            // 平时, 期末, 平时比例, 期末比例, 预期总评
            "83, 68, 30, 70, 72.5",
            "100, 78, 30, 70, 84.6",
            "85, 92, 30, 70, 89.9",
            "85, 92, 50, 50, 88.5",
            "84.5, 84.75, 33.33, 66.67, 84.7",
            "59.5, 59.8, 20.5, 79.5, 59.7",
            "100, 0, 0, 100, 0.0",
            "78, 0, 100, 0, 78.0"
    })
    void totalSupportsCustomPercentageWeights(String usual, String exam, String usualWeight,
                                                String examWeight, String expected) {
        BigDecimal actual = GradePolicy.total(new BigDecimal(usual), new BigDecimal(exam),
                new BigDecimal(usualWeight), new BigDecimal(examWeight));
        assertEquals(1, actual.scale());
        assertEquals(new BigDecimal(expected), actual);
    }

    @Test
    void customWeightChangesGradePointAtBoundary() {
        BigDecimal total = GradePolicy.total(new BigDecimal("100"), new BigDecimal("78"),
                new BigDecimal("30"), new BigDecimal("70"));
        assertEquals(new BigDecimal("84.6"), total);
        assertEquals(new BigDecimal("3.30"), GradePolicy.gradePoint(total));
    }

    @Test
    void invalidWeightsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> GradePolicy.requireValidWeights(new BigDecimal("30"), new BigDecimal("60")));
        assertThrows(IllegalArgumentException.class,
                () -> GradePolicy.requireValidWeights(new BigDecimal("-10"), new BigDecimal("110")));
        assertThrows(IllegalArgumentException.class,
                () -> GradePolicy.requireValidWeights(new BigDecimal("33.333"), new BigDecimal("66.667")));
        assertThrows(IllegalArgumentException.class,
                () -> GradePolicy.requireValidWeights(null, new BigDecimal("60")));
    }

    @Test
    void validBoundaryWeightsAreAccepted() {
        GradePolicy.requireValidWeights(new BigDecimal("0"), new BigDecimal("100"));
        GradePolicy.requireValidWeights(new BigDecimal("33.33"), new BigDecimal("66.67"));
        GradePolicy.requireValidWeights(new BigDecimal("100.00"), new BigDecimal("0.00"));
    }

    @ParameterizedTest
    @CsvSource({
            "100, 4.00", "90, 4.00", "89.9, 3.70", "85, 3.70", "84.9, 3.30",
            "82, 3.30", "81.9, 3.00", "78, 3.00", "77.9, 2.70", "75, 2.70",
            "74.9, 2.30", "72, 2.30", "71.9, 2.00", "68, 2.00", "67.9, 1.50",
            "64, 1.50", "63.9, 1.00", "60, 1.00", "59.9, 0.00", "0, 0.00"
    })
    void gradePointMatchesFourPointScaleBoundaries(String total, String expected) {
        assertEquals(new BigDecimal(expected), GradePolicy.gradePoint(new BigDecimal(total)));
    }

    @ParameterizedTest
    @CsvSource({
            "100, 优秀", "90, 优秀", "89.9, 良好", "80, 良好", "79.9, 中等",
            "70, 中等", "69.9, 及格", "60, 及格", "59.9, 不及格", "0, 不及格"
    })
    void levelMatchesScoreBoundaries(String total, String expected) {
        assertEquals(expected, GradePolicy.level(new BigDecimal(total)));
    }

    @Test
    void nullTotalHasNotEnteredLevel() {
        assertEquals("未录入", GradePolicy.level(null));
    }
}
