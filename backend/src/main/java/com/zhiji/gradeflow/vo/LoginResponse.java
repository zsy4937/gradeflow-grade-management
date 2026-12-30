package com.zhiji.gradeflow.vo;

public record LoginResponse(String token, ProfileView user, long expiresIn) {
}
