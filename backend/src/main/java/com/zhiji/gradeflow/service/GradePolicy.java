package com.zhiji.gradeflow.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 成绩计算规则集中定义：每个教学班可独立设置平时与期末的百分比权重，
 * 默认平时占40%、期末占60%；总评按百分制加权后保留一位小数。
 * 绩点采用4.0制，不及格绩点为0。
 */
public final class GradePolicy {
    public static final BigDecimal HUNDRED = new BigDecimal("100");
    public static final BigDecimal DEFAULT_USUAL_WEIGHT = new BigDecimal("40");
    public static final BigDecimal DEFAULT_EXAM_WEIGHT = new BigDecimal("60");

    private GradePolicy() {
    }

    /**
     * 使用默认的 40% / 60% 比例计算总评，保留给无需自定义比例的调用方。
     */
    public static BigDecimal total(BigDecimal usual, BigDecimal exam) {
        return total(usual, exam, DEFAULT_USUAL_WEIGHT, DEFAULT_EXAM_WEIGHT);
    }

    /**
     * 按百分数权重计算：总评 =（平时成绩 × 平时权重 + 期末成绩 × 期末权重）÷ 100。
     * 先精确求和，再一次性四舍五入到一位小数，避免分步舍入误差。
     */
    public static BigDecimal total(BigDecimal usual, BigDecimal exam, BigDecimal usualWeight, BigDecimal examWeight) {
        requireValidWeights(usualWeight, examWeight);
        return usual.multiply(usualWeight).add(exam.multiply(examWeight))
                .divide(HUNDRED, 1, RoundingMode.HALF_UP);
    }

    /**
     * 校验百分比权重：非空、0~100、最多两位小数，且两项之和必须为 100。
     * 允许 0% / 100% 或 100% / 0% 的极端考核方案。
     */
    public static void requireValidWeights(BigDecimal usualWeight, BigDecimal examWeight) {
        if (usualWeight == null || examWeight == null) {
            throw new IllegalArgumentException("请输入平时与期末成绩比例");
        }
        if (usualWeight.compareTo(BigDecimal.ZERO) < 0 || usualWeight.compareTo(HUNDRED) > 0
                || examWeight.compareTo(BigDecimal.ZERO) < 0 || examWeight.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("成绩比例须在0%到100%之间");
        }
        if (usualWeight.stripTrailingZeros().scale() > 2 || examWeight.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("成绩比例最多保留两位小数");
        }
        if (usualWeight.add(examWeight).compareTo(HUNDRED) != 0) {
            throw new IllegalArgumentException("平时与期末成绩比例之和必须为100%");
        }
    }

    public static BigDecimal gradePoint(BigDecimal total) {
        BigDecimal point;
        if (total.compareTo(new BigDecimal("90")) >= 0) {
            point = new BigDecimal("4.00");
        } else if (total.compareTo(new BigDecimal("85")) >= 0) {
            point = new BigDecimal("3.70");
        } else if (total.compareTo(new BigDecimal("82")) >= 0) {
            point = new BigDecimal("3.30");
        } else if (total.compareTo(new BigDecimal("78")) >= 0) {
            point = new BigDecimal("3.00");
        } else if (total.compareTo(new BigDecimal("75")) >= 0) {
            point = new BigDecimal("2.70");
        } else if (total.compareTo(new BigDecimal("72")) >= 0) {
            point = new BigDecimal("2.30");
        } else if (total.compareTo(new BigDecimal("68")) >= 0) {
            point = new BigDecimal("2.00");
        } else if (total.compareTo(new BigDecimal("64")) >= 0) {
            point = new BigDecimal("1.50");
        } else if (total.compareTo(new BigDecimal("60")) >= 0) {
            point = new BigDecimal("1.00");
        } else {
            point = new BigDecimal("0.00");
        }
        return point.setScale(2, RoundingMode.HALF_UP);
    }

    public static String level(BigDecimal total) {
        if (total == null) {
            return "未录入";
        }
        if (total.compareTo(new BigDecimal("90")) >= 0) {
            return "优秀";
        }
        if (total.compareTo(new BigDecimal("80")) >= 0) {
            return "良好";
        }
        if (total.compareTo(new BigDecimal("70")) >= 0) {
            return "中等";
        }
        if (total.compareTo(new BigDecimal("60")) >= 0) {
            return "及格";
        }
        return "不及格";
    }
}
