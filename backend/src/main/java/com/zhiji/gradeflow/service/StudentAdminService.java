package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.common.BusinessException;
import com.zhiji.gradeflow.common.PageResult;
import com.zhiji.gradeflow.common.PasswordService;
import com.zhiji.gradeflow.dto.StudentRequest;
import com.zhiji.gradeflow.entity.ClassGroup;
import com.zhiji.gradeflow.entity.Enrollment;
import com.zhiji.gradeflow.entity.Student;
import com.zhiji.gradeflow.entity.User;
import com.zhiji.gradeflow.mapper.ClassMapper;
import com.zhiji.gradeflow.mapper.EnrollmentMapper;
import com.zhiji.gradeflow.mapper.OfferingMapper;
import com.zhiji.gradeflow.mapper.StudentMapper;
import com.zhiji.gradeflow.mapper.UserMapper;
import com.zhiji.gradeflow.vo.StudentRow;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudentAdminService {
    private final StudentMapper studentMapper;
    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final OfferingMapper offeringMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final PasswordService passwordService;
    private final String defaultPassword;

    public StudentAdminService(StudentMapper studentMapper, UserMapper userMapper, ClassMapper classMapper,
                               OfferingMapper offeringMapper, EnrollmentMapper enrollmentMapper,
                               PasswordService passwordService,
                               @Value("${app.demo.default-password:Demo@123456}") String defaultPassword) {
        this.studentMapper = studentMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.offeringMapper = offeringMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.passwordService = passwordService;
        this.defaultPassword = defaultPassword;
    }

    public PageResult<StudentRow> page(String keyword, Long classId, String status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = clean(keyword);
        String st = clean(status);
        List<StudentRow> rows = studentMapper.findPage(kw, classId, st, (safePage - 1) * safeSize, safeSize);
        long total = studentMapper.count(kw, classId, st);
        return new PageResult<>(rows, total, safePage, safeSize);
    }

    @Transactional
    public StudentRow create(StudentRequest request) {
        String studentNo = request.studentNo().trim();
        if (userMapper.findByUsername(studentNo) != null || studentMapper.findByStudentNo(studentNo) != null) {
            throw new BusinessException(409, "该学号已存在，请检查后重试");
        }
        ClassGroup group = requireClass(request.classId());
        boolean useDefault = clean(request.password()) == null;
        String rawPassword = useDefault ? defaultPassword : request.password();
        validatePassword(rawPassword);

        User user = new User();
        user.username = studentNo;
        user.passwordHash = passwordService.hash(rawPassword);
        user.role = "STUDENT";
        user.realName = request.name().trim();
        user.enabled = true;
        user.mustChangePassword = useDefault;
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
        student.status = "ACTIVE";
        studentMapper.insert(student);
        syncDraftEnrollments(student.id, group.id);
        return studentMapper.findRowById(student.id);
    }

    @Transactional
    public StudentRow update(Long id, StudentRequest request) {
        Student student = studentMapper.findById(id);
        if (student == null) {
            throw new BusinessException(404, "学生不存在或已被移除");
        }
        String studentNo = request.studentNo().trim();
        if (!student.studentNo.equals(studentNo)) {
            throw new BusinessException("学号创建后不可修改，如需更正请联系数据库管理员");
        }
        ClassGroup group = requireClass(request.classId());
        User user = userMapper.findById(student.userId);
        if (user == null) {
            throw new BusinessException("学生关联的账号不存在");
        }
        boolean classChanged = !student.classId.equals(group.id);
        student.name = request.name().trim();
        student.gender = request.gender();
        student.classId = group.id;
        if (classChanged) {
            student.enrollmentYear = group.gradeYear;
        }
        student.phone = clean(request.phone());
        student.email = clean(request.email());
        studentMapper.update(student);
        userMapper.updateRealName(student.userId, student.name);

        if (classChanged) {
            for (Long enrollmentId : enrollmentMapper.findDeletableDraftIdsByStudent(student.id)) {
                enrollmentMapper.deleteById(enrollmentId);
            }
            if ("ACTIVE".equals(student.status)) {
                syncDraftEnrollments(student.id, group.id);
            }
        }
        if (clean(request.password()) != null) {
            validatePassword(request.password());
            userMapper.updatePassword(student.userId, passwordService.hash(request.password()), true);
        }
        return studentMapper.findRowById(student.id);
    }

    @Transactional
    public StudentRow updateStatus(Long id, String status) {
        Student student = studentMapper.findById(id);
        if (student == null) {
            throw new BusinessException(404, "学生不存在或已被移除");
        }
        if ("ACTIVE".equals(status)) {
            userMapper.updateEnabled(student.userId, true);
            studentMapper.updateStatus(id, "ACTIVE");
            syncDraftEnrollments(id, student.classId);
        } else if ("INACTIVE".equals(status)) {
            userMapper.updateEnabled(student.userId, false);
            studentMapper.updateStatus(id, "INACTIVE");
        } else {
            throw new BusinessException("不支持的学生状态");
        }
        return studentMapper.findRowById(id);
    }

    private void syncDraftEnrollments(Long studentId, Long classId) {
        for (Long offeringId : offeringMapper.findDraftIdsByClass(classId)) {
            if (enrollmentMapper.countByOfferingAndStudent(offeringId, studentId) == 0) {
                Enrollment enrollment = new Enrollment();
                enrollment.studentId = studentId;
                enrollment.offeringId = offeringId;
                enrollmentMapper.insert(enrollment);
            }
        }
    }

    private ClassGroup requireClass(Long classId) {
        ClassGroup group = classMapper.findById(classId);
        if (group == null) {
            throw new BusinessException("所选班级不存在，请刷新后重选");
        }
        return group;
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 64) {
            throw new BusinessException("密码长度须为8-64位");
        }
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
