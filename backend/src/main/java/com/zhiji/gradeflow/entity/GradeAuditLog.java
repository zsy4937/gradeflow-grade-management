package com.zhiji.gradeflow.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class GradeAuditLog {
    public Long id;
    public Long gradeId;
    public Long offeringId;
    public String action;
    public BigDecimal oldScore;
    public BigDecimal newScore;
    public String reason;
    public Long operatorId;
    public LocalDateTime createdAt;
}
