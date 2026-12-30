package com.zhiji.gradeflow.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Semester {
    public Long id;
    public String name;
    public LocalDate startDate;
    public LocalDate endDate;
    public Boolean current;
    public LocalDateTime createdAt;
}
