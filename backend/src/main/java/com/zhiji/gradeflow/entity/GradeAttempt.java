package com.zhiji.gradeflow.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 追加在初修成绩之外的补考、重修记录。 */
public class GradeAttempt {
    public Long id;
    public Long enrollmentId;
    public String attemptType;
    public Integer attemptNo;
    public BigDecimal usualScore;
    public BigDecimal examScore;
    public BigDecimal usualWeight;
    public BigDecimal examWeight;
    public BigDecimal totalScore;
    public BigDecimal gradePoint;
    public Long enteredBy;
    public LocalDateTime createdAt;
}
