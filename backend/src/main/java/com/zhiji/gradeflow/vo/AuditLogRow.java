package com.zhiji.gradeflow.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AuditLogRow(
        Long id,
        Long offeringId,
        String courseName,
        String offeringName,
        Long gradeId,
        String studentNo,
        String studentName,
        String action,
        BigDecimal oldScore,
        BigDecimal newScore,
        String reason,
        String operatorName,
        LocalDateTime createdAt
) {
}
