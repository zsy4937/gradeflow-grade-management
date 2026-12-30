package com.zhiji.gradeflow.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Grade {
    public Long id;
    public Long enrollmentId;
    public BigDecimal usualScore;
    public BigDecimal examScore;
    public BigDecimal totalScore;
    public BigDecimal gradePoint;
    public Long enteredBy;
    public LocalDateTime enteredAt;
    public LocalDateTime updatedAt;
}
