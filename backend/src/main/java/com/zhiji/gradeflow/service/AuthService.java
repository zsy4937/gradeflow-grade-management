package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.common.AuthContext;
import com.zhiji.gradeflow.common.AuthUser;
import com.zhiji.gradeflow.common.BusinessException;
import com.zhiji.gradeflow.common.JwtService;
import com.zhiji.gradeflow.common.PasswordService;
import com.zhiji.gradeflow.dto.ChangePasswordRequest;
import com.zhiji.gradeflow.dto.LoginRequest;
import com.zhiji.gradeflow.dto.RegisterRequest;
import com.zhiji.gradeflow.dto.UpdateProfileRequest;
import com.zhiji.gradeflow.entity.ClassGroup;
import com.zhiji.gradeflow.entity.Major;
import com.zhiji.gradeflow.entity.Student;
import com.zhiji.gradeflow.entity.Teacher;
import com.zhiji.gradeflow.entity.User;
import com.zhiji.gradeflow.mapper.ClassMapper;
import com.zhiji.gradeflow.mapper.MajorMapper;
import com.zhiji.gradeflow.mapper.StudentMapper;
import com.zhiji.gradeflow.mapper.TeacherMapper;
import com.zhiji.gradeflow.mapper.UserMapper;
import com.zhiji.gradeflow.vo.LoginResponse;
import com.zhiji.gradeflow.vo.ProfileView;
import com.zhiji.gradeflow.vo.StudentRow;
import com.zhiji.gradeflow.vo.TeacherRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserMapper userMapper;
    private final StudentMapper studentMapper;
    private final TeacherMapper teacherMapper;
    private final ClassMapper classMapper;
    private final MajorMapper majorMapper;
    private final PasswordService passwordService;
    private final JwtService jwtService;

    public AuthService(UserMapper userMapper, StudentMapper studentMapper, TeacherMapper teacherMapper,
                       ClassMapper classMapper, MajorMapper majorMapper, PasswordService passwordService,
                       JwtService jwtService) {
        this.userMapper = userMapper;
        this.studentMapper = studentMapper;
        this.teacherMapper = teacherMapper;
        this.classMapper = classMapper;
        this.majorMapper = majorMapper;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim();
        User user = userMapper.findByUsername(username);
        if (user == null || !passwordService.matches(request.password(), user.passwordHash)) {
            throw new BusinessException(401, "用户名或密码不正确");
        }
        if (!Boolean.TRUE.equals(user.enabled)) {
            if ("STUDENT".equals(user.role)) {
                Student student = studentMapper.findByUserId(user.id);
                if (student != null && "PENDING".equals(student.status)) {
                    throw new BusinessException(403, "注册申请正在审核中，请耐心等待教务管理员审核");
                }
            }
            throw new BusinessException(403, "账号已停用，请联系教务管理员");
        }
        userMapper.updateLastLogin(user.id);
        String token = jwtService.create(new AuthUser(user.id, user.username, user.role, user.realName));
        return new LoginResponse(token, toProfile(user), jwtService.getTtlSeconds());
    }

    @Transactional
    public void register(RegisterRequest request) {
        String studentNo = request.studentNo().trim();
        if (userMapper.findByUsername(studentNo) != null || studentMapper.findByStudentNo(studentNo) != null) {
            throw new BusinessException(409, "该学号已存在，如为本人账号请直接登录或联系教务管理员");
        }
        ClassGroup group = classMapper.findById(request.classId());
        if (group == null) {
            throw new BusinessException("所选班级不存在");
        }
        Major major = majorMapper.findById(request.majorId());
        if (major == null) {
            throw new BusinessException("所选专业不存在");
        }
        if (!group.majorId.equals(major.id)) {
            throw new BusinessException("所选专业与班级不匹配，请重新选择");
        }
        User user = new User();
        user.username = studentNo;
        user.passwordHash = passwordService.hash(request.password());
        user.role = "STUDENT";
        user.realName = request.name().trim();
        user.enabled = false;
        user.mustChangePassword = false;
        userMapper.insert(user);

        Student student = new Student();
        student.userId = user.id;
        student.studentNo = studentNo;
        student.name = request.name().trim();
        student.gender = request.gender();
        student.classId = group.id;
        student.enrollmentYear = group.gradeYear;
        student.phone = clean(request.phone());
        student.email = clean(request.email());
        student.status = "PENDING";
        studentMapper.insert(student);
    }

    public ProfileView currentProfile() {
        User user = userMapper.findById(AuthContext.get().userId());
        if (user == null) {
            throw new BusinessException(401, "账号不存在，请重新登录");
        }
        return toProfile(user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        Long userId = AuthContext.get().userId();
        User user = userMapper.findById(userId);
        if (user == null || !passwordService.matches(request.oldPassword(), user.passwordHash)) {
            throw new BusinessException("当前密码不正确");
        }
        if (request.oldPassword().equals(request.newPassword())) {
            throw new BusinessException("新密码不能与当前密码相同");
        }
        userMapper.updatePassword(userId, passwordService.hash(request.newPassword()), false);
    }

    @Transactional
    public ProfileView updateProfile(UpdateProfileRequest request) {
        AuthUser auth = AuthContext.get();
        User user = userMapper.findById(auth.userId());
        if (user == null) {
            throw new BusinessException(401, "账号不存在，请重新登录");
        }
        String name = request.realName().trim();
        String phone = clean(request.phone());
        String email = clean(request.email());
        userMapper.updateRealName(user.id, name);
        if ("STUDENT".equals(user.role)) {
            Student student = studentMapper.findByUserId(user.id);
            if (student != null) {
                studentMapper.updateContact(student.id, name, phone, email);
            }
        } else if ("TEACHER".equals(user.role)) {
            Teacher teacher = teacherMapper.findByUserId(user.id);
            if (teacher != null) {
                teacherMapper.updateContact(teacher.id, name, phone, email);
            }
        }
        return toProfile(userMapper.findById(user.id));
    }

    public ProfileView toProfile(User user) {
        if ("STUDENT".equals(user.role)) {
            StudentRow row = studentMapper.findRowByUserId(user.id);
            if (row != null) {
                return new ProfileView(user.id, row.id(), null, user.username, user.role, row.name(), row.gender(),
                        row.studentNo(), null, row.className(), row.majorName(), row.enrollmentYear(), null, null,
                        row.phone(), row.email(), user.mustChangePassword, user.createdAt);
            }
        } else if ("TEACHER".equals(user.role)) {
            TeacherRow row = teacherMapper.findRowByUserId(user.id);
            if (row != null) {
                return new ProfileView(user.id, null, row.id(), user.username, user.role, row.name(), null,
                        null, row.teacherNo(), null, null, null, row.title(), row.department(),
                        row.phone(), row.email(), user.mustChangePassword, user.createdAt);
            }
        }
        return new ProfileView(user.id, null, null, user.username, user.role, user.realName, null,
                null, null, null, null, null, null, "教务处", null, null,
                user.mustChangePassword, user.createdAt);
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
