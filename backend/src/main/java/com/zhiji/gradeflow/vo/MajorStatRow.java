package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;

public record MajorStatRow(String majorName, Long studentCount, BigDecimal avgScore, BigDecimal passRate) {
}
