package com.zhiji.gradeflow.common;

import com.zhiji.gradeflow.entity.User;
import com.zhiji.gradeflow.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtService jwtService;
    private final UserMapper userMapper;

    public AuthInterceptor(JwtService jwtService, UserMapper userMapper) {
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new BusinessException(401, "请先登录后再操作");
        }
        JwtService.JwtPayload payload = jwtService.parse(authorization.substring(7).trim());
        User user = userMapper.findById(payload.uid());
        if (user == null || !Boolean.TRUE.equals(user.enabled)) {
            throw new BusinessException(401, "账号已停用或不存在，请联系管理员");
        }
        AuthUser authUser = new AuthUser(user.id, user.username, user.role, user.realName);

        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.startsWith("/api/admin/") && !"ADMIN".equals(authUser.role())) {
            throw new BusinessException(403, "当前账号无权访问教务管理功能");
        }
        if (path.startsWith("/api/teacher/") && !"TEACHER".equals(authUser.role())) {
            throw new BusinessException(403, "当前账号无权访问教师教学功能");
        }
        if (path.startsWith("/api/student/") && !"STUDENT".equals(authUser.role())) {
            throw new BusinessException(403, "当前账号无权访问学生成绩功能");
        }
        AuthContext.set(authUser);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }
}
