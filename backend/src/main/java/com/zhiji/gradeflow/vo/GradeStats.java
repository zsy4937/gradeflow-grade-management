package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;
import java.util.List;

public record GradeStats(
        Integer total,
        Integer graded,
        Integer pending,
        BigDecimal average,
        BigDecimal highest,
        BigDecimal lowest,
        BigDecimal passRate,
        List<DistributionRow> distribution
) {
}
