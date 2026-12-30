package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.common.BusinessException;
import com.zhiji.gradeflow.common.PageResult;
import com.zhiji.gradeflow.common.PasswordService;
import com.zhiji.gradeflow.dto.TeacherRequest;
import com.zhiji.gradeflow.entity.Teacher;
import com.zhiji.gradeflow.entity.User;
import com.zhiji.gradeflow.mapper.TeacherMapper;
import com.zhiji.gradeflow.mapper.UserMapper;
import com.zhiji.gradeflow.vo.TeacherRow;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TeacherAdminService {
    private final TeacherMapper teacherMapper;
    private final UserMapper userMapper;
    private final PasswordService passwordService;
    private final String defaultPassword;

    public TeacherAdminService(TeacherMapper teacherMapper, UserMapper userMapper, PasswordService passwordService,
                               @Value("${app.demo.default-password:Demo@123456}") String defaultPassword) {
        this.teacherMapper = teacherMapper;
        this.userMapper = userMapper;
        this.passwordService = passwordService;
        this.defaultPassword = defaultPassword;
    }

    public PageResult<TeacherRow> page(String keyword, String department, String status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = clean(keyword);
        String dept = clean(department);
        String st = clean(status);
        List<TeacherRow> rows = teacherMapper.findPage(kw, dept, st, (safePage - 1) * safeSize, safeSize);
        return new PageResult<>(rows, teacherMapper.count(kw, dept, st), safePage, safeSize);
    }

    @Transactional
    public TeacherRow create(TeacherRequest request) {
        String teacherNo = request.teacherNo().trim();
        if (userMapper.findByUsername(teacherNo) != null || teacherMapper.findByTeacherNo(teacherNo) != null) {
            throw new BusinessException(409, "该工号已存在，请检查后重试");
        }
        boolean useDefault = clean(request.password()) == null;
        String rawPassword = useDefault ? defaultPassword : request.password();
        validatePassword(rawPassword);

        User user = new User();
        user.username = teacherNo;
        user.passwordHash = passwordService.hash(rawPassword);
        user.role = "TEACHER";
        user.realName = request.name().trim();
        user.enabled = true;
        user.mustChangePassword = useDefault;
        userMapper.insert(user);

        Teacher teacher = new Teacher();
        teacher.userId = user.id;
        teacher.teacherNo = teacherNo;
        teacher.name = request.name().trim();
        teacher.title = defaultIfBlank(request.title(), "讲师");
        teacher.department = defaultIfBlank(request.department(), "信息工程学院");
        teacher.phone = clean(request.phone());
        teacher.email = clean(request.email());
        teacher.status = "ACTIVE";
        teacherMapper.insert(teacher);
        return teacherMapper.findRowById(teacher.id);
    }

    @Transactional
    public TeacherRow update(Long id, TeacherRequest request) {
        Teacher teacher = teacherMapper.findById(id);
        if (teacher == null) {
            throw new BusinessException(404, "教师不存在或已被移除");
        }
        String teacherNo = request.teacherNo().trim();
        if (!teacher.teacherNo.equals(teacherNo)) {
            throw new BusinessException("工号创建后不可修改");
        }
        teacher.name = request.name().trim();
        teacher.title = defaultIfBlank(request.title(), "讲师");
        teacher.department = defaultIfBlank(request.department(), "信息工程学院");
        teacher.phone = clean(request.phone());
        teacher.email = clean(request.email());
        teacherMapper.update(teacher);
        userMapper.updateRealName(teacher.userId, teacher.name);
        if (clean(request.password()) != null) {
            validatePassword(request.password());
            userMapper.updatePassword(teacher.userId, passwordService.hash(request.password()), true);
        }
        return teacherMapper.findRowById(id);
    }

    @Transactional
    public TeacherRow updateStatus(Long id, String status) {
        Teacher teacher = teacherMapper.findById(id);
        if (teacher == null) {
            throw new BusinessException(404, "教师不存在或已被移除");
        }
        if (!"ACTIVE".equals(status) && !"INACTIVE".equals(status)) {
            throw new BusinessException("不支持的教师状态");
        }
        teacherMapper.updateStatus(id, status);
        userMapper.updateEnabled(teacher.userId, "ACTIVE".equals(status));
        return teacherMapper.findRowById(id);
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 64) {
            throw new BusinessException("密码长度须为8-64位");
        }
    }

    private String defaultIfBlank(String value, String fallback) {
        String cleaned = clean(value);
        return cleaned == null ? fallback : cleaned;
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
