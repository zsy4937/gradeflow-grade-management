package com.zhiji.gradeflow.entity;

import java.time.LocalDateTime;

public class Offering {
    public Long id;
    public String code;
    public String name;
    public Long courseId;
    public Long teacherId;
    public Long semesterId;
    public String status;
    public java.math.BigDecimal usualWeight;
    public java.math.BigDecimal examWeight;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
