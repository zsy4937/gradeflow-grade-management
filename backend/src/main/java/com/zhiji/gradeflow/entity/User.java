package com.zhiji.gradeflow.entity;

import java.time.LocalDateTime;

public class User {
    public Long id;
    public String username;
    public String passwordHash;
    public String role;
    public String realName;
    public Boolean enabled;
    public Boolean mustChangePassword;
    public LocalDateTime lastLoginAt;
    public LocalDateTime createdAt;
}
