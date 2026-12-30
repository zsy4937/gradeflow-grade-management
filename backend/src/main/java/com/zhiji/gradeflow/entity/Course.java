package com.zhiji.gradeflow.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Course {
    public Long id;
    public String code;
    public String name;
    public BigDecimal credit;
    public Integer hours;
    public String category;
    public String department;
    public String description;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
