package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.common.BusinessException;
import com.zhiji.gradeflow.common.PageResult;
import com.zhiji.gradeflow.dto.ClassRequest;
import com.zhiji.gradeflow.dto.CourseRequest;
import com.zhiji.gradeflow.dto.MajorRequest;
import com.zhiji.gradeflow.dto.OfferingRequest;
import com.zhiji.gradeflow.dto.SemesterRequest;
import com.zhiji.gradeflow.dto.UnlockRequest;
import com.zhiji.gradeflow.vo.AuditLogRow;
import com.zhiji.gradeflow.entity.ClassGroup;
import com.zhiji.gradeflow.entity.Course;
import com.zhiji.gradeflow.entity.Enrollment;
import com.zhiji.gradeflow.entity.GradeAuditLog;
import com.zhiji.gradeflow.entity.Major;
import com.zhiji.gradeflow.entity.Offering;
import com.zhiji.gradeflow.entity.Semester;
import com.zhiji.gradeflow.entity.Teacher;
import com.zhiji.gradeflow.entity.User;
import com.zhiji.gradeflow.mapper.AuditLogMapper;
import com.zhiji.gradeflow.mapper.ClassMapper;
import com.zhiji.gradeflow.mapper.CourseMapper;
import com.zhiji.gradeflow.mapper.EnrollmentMapper;
import com.zhiji.gradeflow.mapper.GradeMapper;
import com.zhiji.gradeflow.mapper.MajorMapper;
import com.zhiji.gradeflow.mapper.OfferingMapper;
import com.zhiji.gradeflow.mapper.SemesterMapper;
import com.zhiji.gradeflow.mapper.StudentMapper;
import com.zhiji.gradeflow.mapper.TeacherMapper;
import com.zhiji.gradeflow.mapper.UserMapper;
import com.zhiji.gradeflow.vo.ClassRow;
import com.zhiji.gradeflow.vo.CourseRow;
import com.zhiji.gradeflow.vo.MajorRow;
import com.zhiji.gradeflow.vo.OfferingRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AcademicAdminService {
    private final MajorMapper majorMapper;
    private final ClassMapper classMapper;
    private final SemesterMapper semesterMapper;
    private final CourseMapper courseMapper;
    private final OfferingMapper offeringMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final StudentMapper studentMapper;
    private final TeacherMapper teacherMapper;
    private final GradeMapper gradeMapper;
    private final AuditLogMapper auditLogMapper;
    private final UserMapper userMapper;

    public AcademicAdminService(MajorMapper majorMapper, ClassMapper classMapper, SemesterMapper semesterMapper,
                                CourseMapper courseMapper, OfferingMapper offeringMapper,
                                EnrollmentMapper enrollmentMapper, StudentMapper studentMapper, TeacherMapper teacherMapper,
                                GradeMapper gradeMapper, AuditLogMapper auditLogMapper, UserMapper userMapper) {
        this.majorMapper = majorMapper;
        this.classMapper = classMapper;
        this.semesterMapper = semesterMapper;
        this.courseMapper = courseMapper;
        this.offeringMapper = offeringMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.studentMapper = studentMapper;
        this.teacherMapper = teacherMapper;
        this.gradeMapper = gradeMapper;
        this.auditLogMapper = auditLogMapper;
        this.userMapper = userMapper;
    }

    // ---------- 专业 ----------
    public List<MajorRow> listMajors(String keyword) {
        return majorMapper.findAll(clean(keyword));
    }

    @Transactional
    public MajorRow createMajor(MajorRequest request) {
        String code = code(request.code());
        if (majorMapper.findByCode(code) != null) {
            throw new BusinessException(409, "专业代码 " + code + " 已存在");
        }
        Major major = new Major();
        major.code = code;
        major.name = request.name().trim();
        major.durationYears = request.durationYears();
        majorMapper.insert(major);
        return majorMapper.findRowById(major.id);
    }

    @Transactional
    public MajorRow updateMajor(Long id, MajorRequest request) {
        requireMajor(id);
        String code = code(request.code());
        Major sameCode = majorMapper.findByCode(code);
        if (sameCode != null && !sameCode.id.equals(id)) {
            throw new BusinessException(409, "专业代码 " + code + " 已被其他专业使用");
        }
        Major major = new Major();
        major.id = id;
        major.code = code;
        major.name = request.name().trim();
        major.durationYears = request.durationYears();
        majorMapper.update(major);
        return majorMapper.findRowById(id);
    }

    @Transactional
    public void deleteMajor(Long id) {
        requireMajor(id);
        if (majorMapper.countClasses(id) > 0) {
            throw new BusinessException("该专业下仍有班级，请先调整或删除班级后再试");
        }
        if (majorMapper.countStudents(id) > 0) {
            throw new BusinessException("该专业下仍有学生档案，不能删除");
        }
        majorMapper.deleteById(id);
    }

    // ---------- 班级 ----------
    public List<ClassRow> listClasses(String keyword, Long majorId) {
        return classMapper.findAll(clean(keyword), majorId);
    }

    @Transactional
    public ClassRow createClass(ClassRequest request) {
        requireMajor(request.majorId());
        String name = request.name().trim();
        if (classMapper.findByMajorAndName(request.majorId(), name) != null) {
            throw new BusinessException(409, "该专业下已存在同名班级");
        }
        ClassGroup group = new ClassGroup();
        group.majorId = request.majorId();
        group.name = name;
        group.gradeYear = request.gradeYear();
        classMapper.insert(group);
        return classMapper.findRowById(group.id);
    }

    @Transactional
    public ClassRow updateClass(Long id, ClassRequest request) {
        ClassGroup old = requireClass(id);
        requireMajor(request.majorId());
        String name = request.name().trim();
        ClassGroup sameName = classMapper.findByMajorAndName(request.majorId(), name);
        if (sameName != null && !sameName.id.equals(id)) {
            throw new BusinessException(409, "该专业下已存在同名班级");
        }
        if (!old.majorId.equals(request.majorId()) && classMapper.countStudents(id) > 0) {
            throw new BusinessException("班级已有学生，不能变更所属专业");
        }
        ClassGroup group = new ClassGroup();
        group.id = id;
        group.majorId = request.majorId();
        group.name = name;
        group.gradeYear = request.gradeYear();
        classMapper.update(group);
        return classMapper.findRowById(id);
    }

    @Transactional
    public void deleteClass(Long id) {
        requireClass(id);
        if (classMapper.countStudents(id) > 0) {
            throw new BusinessException("该班级仍有学生，请先调整学生所属班级");
        }
        if (offeringMapper.countOfferingsByClass(id) > 0) {
            throw new BusinessException("该班级已被教学班引用，无法删除");
        }
        classMapper.deleteById(id);
    }

    // ---------- 学期 ----------
    public List<Semester> listSemesters() {
        return semesterMapper.findAll();
    }

    @Transactional
    public Semester createSemester(SemesterRequest request) {
        String name = request.name().trim();
        if (semesterMapper.findByName(name) != null) {
            throw new BusinessException(409, "学期名称已存在");
        }
        boolean becomeCurrent = Boolean.TRUE.equals(request.current()) || semesterMapper.findCurrent() == null;
        if (becomeCurrent) {
            semesterMapper.clearCurrent();
        }
        Semester semester = new Semester();
        semester.name = name;
        semester.startDate = request.startDate();
        semester.endDate = request.endDate();
        semester.current = becomeCurrent;
        semesterMapper.insert(semester);
        return semesterMapper.findById(semester.id);
    }

    @Transactional
    public Semester updateSemester(Long id, SemesterRequest request) {
        Semester old = requireSemester(id);
        String name = request.name().trim();
        Semester sameName = semesterMapper.findByName(name);
        if (sameName != null && !sameName.id.equals(id)) {
            throw new BusinessException(409, "学期名称已存在");
        }
        boolean wasCurrent = Boolean.TRUE.equals(old.current);
        boolean becomeCurrent = Boolean.TRUE.equals(request.current());
        if (wasCurrent && !becomeCurrent) {
            throw new BusinessException("每学年至少保留一个当前学期，请先将其他学期设为当前");
        }
        if (becomeCurrent && !wasCurrent) {
            semesterMapper.clearCurrent();
        }
        Semester semester = new Semester();
        semester.id = id;
        semester.name = name;
        semester.startDate = request.startDate();
        semester.endDate = request.endDate();
        semester.current = becomeCurrent;
        semesterMapper.update(semester);
        return semesterMapper.findById(id);
    }

    @Transactional
    public void deleteSemester(Long id) {
        Semester old = requireSemester(id);
        if (Boolean.TRUE.equals(old.current)) {
            throw new BusinessException("当前学期不能删除，请先切换当前学期");
        }
        if (semesterMapper.countOfferings(id) > 0) {
            throw new BusinessException("该学期下已有开课记录，无法删除");
        }
        semesterMapper.deleteById(id);
    }

    // ---------- 课程库 ----------
    public PageResult<CourseRow> pageCourses(String keyword, String category, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        List<CourseRow> rows = courseMapper.findPage(clean(keyword), clean(category), offset, safeSize);
        return new PageResult<>(rows, courseMapper.count(clean(keyword), clean(category)), safePage, safeSize);
    }

    @Transactional
    public CourseRow createCourse(CourseRequest request) {
        String code = code(request.code());
        if (courseMapper.findByCode(code) != null) {
            throw new BusinessException(409, "课程代码 " + code + " 已存在");
        }
        Course course = new Course();
        fillCourse(course, request);
        course.code = code;
        courseMapper.insert(course);
        return courseMapper.findRowById(course.id);
    }

    @Transactional
    public CourseRow updateCourse(Long id, CourseRequest request) {
        Course old = courseMapper.findById(id);
        if (old == null) {
            throw new BusinessException("课程不存在或已被移除");
        }
        String code = code(request.code());
        Course sameCode = courseMapper.findByCode(code);
        if (sameCode != null && !sameCode.id.equals(id)) {
            throw new BusinessException(409, "课程代码 " + code + " 已被其他课程使用");
        }
        Course course = new Course();
        fillCourse(course, request);
        course.id = id;
        course.code = code;
        courseMapper.update(course);
        return courseMapper.findRowById(id);
    }

    @Transactional
    public void deleteCourse(Long id) {
        if (courseMapper.findById(id) == null) {
            throw new BusinessException("课程不存在或已被移除");
        }
        if (courseMapper.countOfferings(id) > 0) {
            throw new BusinessException("该课程已被教学班引用，不能删除");
        }
        courseMapper.deleteById(id);
    }

    private void fillCourse(Course course, CourseRequest request) {
        course.name = request.name().trim();
        course.credit = request.credit();
        course.hours = request.hours();
        course.category = request.category();
        course.department = clean(request.department());
        course.description = clean(request.description());
    }

    // ---------- 教学班 ----------
    public PageResult<OfferingRow> pageOfferings(String keyword, Long semesterId, Long teacherId, String status,
                                                  int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        String kw = clean(keyword);
        String st = clean(status);
        List<OfferingRow> rows = offeringMapper.findRows(kw, semesterId, teacherId, st, offset, safeSize);
        return new PageResult<>(rows, offeringMapper.countRows(kw, semesterId, teacherId, st), safePage, safeSize);
    }

    @Transactional
    public OfferingRow createOffering(OfferingRequest request) {
        Course course = requireCourse(request.courseId());
        Teacher teacher = requireTeacher(request.teacherId());
        requireActiveTeacher(teacher);
        requireSemester(request.semesterId());
        List<Long> classIds = normalizeClassIds(request.classIds());
        for (Long classId : classIds) {
            requireClass(classId);
        }
        int sequence = 1;
        String code;
        do {
            code = "OFF-" + request.semesterId() + "-" + course.id + "-" + teacher.id + "-" + sequence;
            sequence++;
        } while (offeringMapper.findByCode(code) != null);

        Offering offering = new Offering();
        offering.code = code;
        offering.name = offeringName(course.name, teacher.name, code);
        offering.courseId = course.id;
        offering.teacherId = teacher.id;
        offering.semesterId = request.semesterId();
        offering.status = "DRAFT";
        offeringMapper.insert(offering);
        addClassesAndEnrollments(offering.id, classIds);
        return offeringMapper.findRowById(offering.id);
    }

    @Transactional
    public OfferingRow updateOffering(Long id, OfferingRequest request) {
        Offering old = requireOffering(id);
        if ("PUBLISHED".equals(old.status)) {
            throw new BusinessException("教学班已发布成绩，请先由教务管理员解锁后再编辑");
        }
        if (gradeMapper.countByOfferingId(id) > 0) {
            throw new BusinessException("教学班已有成绩记录，不能变更课程、教师或授课班级");
        }
        Course course = requireCourse(request.courseId());
        Teacher teacher = requireTeacher(request.teacherId());
        requireActiveTeacher(teacher);
        requireSemester(request.semesterId());
        List<Long> classIds = normalizeClassIds(request.classIds());
        for (Long classId : classIds) {
            requireClass(classId);
        }
        Offering offering = new Offering();
        offering.id = id;
        offering.code = old.code;
        offering.name = offeringName(course.name, teacher.name, old.code);
        offering.courseId = course.id;
        offering.teacherId = teacher.id;
        offering.semesterId = request.semesterId();
        offeringMapper.update(offering);
        enrollmentMapper.deleteByOfferingId(id);
        offeringMapper.deleteOfferingClasses(id);
        addClassesAndEnrollments(id, classIds);
        return offeringMapper.findRowById(id);
    }

    @Transactional
    public void deleteOffering(Long id) {
        Offering old = requireOffering(id);
        if ("PUBLISHED".equals(old.status)) {
            throw new BusinessException("已发布成绩的教学班不能删除");
        }
        if (gradeMapper.countByOfferingId(id) > 0) {
            throw new BusinessException("教学班已有成绩记录，不能删除");
        }
        enrollmentMapper.deleteByOfferingId(id);
        offeringMapper.deleteOfferingClasses(id);
        offeringMapper.deleteById(id);
    }

    @Transactional
    public void unlockOffering(Long id, UnlockRequest request, String operatorUsername) {
        Offering old = requireOffering(id);
        if (!"PUBLISHED".equals(old.status)) {
            throw new BusinessException("仅已发布成绩的教学班需要解锁");
        }
        User operator = userMapper.findByUsername(operatorUsername);
        if (operator == null) {
            throw new BusinessException(401, "登录状态已失效，请重新登录");
        }
        offeringMapper.updateStatus(id, "DRAFT");
        GradeAuditLog log = new GradeAuditLog();
        log.offeringId = id;
        log.gradeId = null;
        log.action = "UNLOCK";
        log.reason = request.reason().trim();
        log.operatorId = operator.id;
        log.createdAt = LocalDateTime.now();
        auditLogMapper.insert(log);
    }

    public PageResult<AuditLogRow> pageAuditLogs(String keyword, String action, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = clean(keyword);
        String act = clean(action);
        List<AuditLogRow> rows = auditLogMapper.findPage(kw, act, (safePage - 1) * safeSize, safeSize);
        return new PageResult<>(rows, auditLogMapper.countPage(kw, act), safePage, safeSize);
    }

    private void addClassesAndEnrollments(Long offeringId, List<Long> classIds) {
        for (Long classId : classIds) {
            offeringMapper.insertOfferingClass(offeringId, classId);
            for (Long studentId : studentMapper.findActiveIdsByClass(classId)) {
                if (enrollmentMapper.countByOfferingAndStudent(offeringId, studentId) == 0) {
                    Enrollment enrollment = new Enrollment();
                    enrollment.studentId = studentId;
                    enrollment.offeringId = offeringId;
                    enrollmentMapper.insert(enrollment);
                }
            }
        }
    }

    private List<Long> normalizeClassIds(List<Long> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            throw new BusinessException("请至少选择一个授课班级");
        }
        Set<Long> unique = new LinkedHashSet<>(classIds);
        if (unique.contains(null)) {
            throw new BusinessException("授课班级参数不正确");
        }
        return List.copyOf(unique);
    }

    private String offeringName(String courseName, String teacherName, String code) {
        int sequence = 1;
        int dash = code == null ? -1 : code.lastIndexOf('-');
        if (dash >= 0) {
            try {
                sequence = Integer.parseInt(code.substring(dash + 1));
            } catch (NumberFormatException ignored) {
                sequence = 1;
            }
        }
        return courseName + " · " + teacherName + (sequence > 1 ? "（" + sequence + "班）" : "");
    }

    private Major requireMajor(Long id) {
        Major major = majorMapper.findById(id);
        if (major == null) {
            throw new BusinessException("专业不存在或已被移除");
        }
        return major;
    }

    private ClassGroup requireClass(Long id) {
        ClassGroup group = classMapper.findById(id);
        if (group == null) {
            throw new BusinessException("班级不存在或已被移除");
        }
        return group;
    }

    private Semester requireSemester(Long id) {
        Semester semester = semesterMapper.findById(id);
        if (semester == null) {
            throw new BusinessException("学期不存在或已被移除");
        }
        return semester;
    }

    private Course requireCourse(Long id) {
        Course course = courseMapper.findById(id);
        if (course == null) {
            throw new BusinessException("课程不存在或已被移除");
        }
        return course;
    }

    private Teacher requireTeacher(Long id) {
        Teacher teacher = teacherMapper.findById(id);
        if (teacher == null) {
            throw new BusinessException("教师不存在或已被移除");
        }
        return teacher;
    }

    private void requireActiveTeacher(Teacher teacher) {
        if (!"ACTIVE".equals(teacher.status)) {
            throw new BusinessException("所选教师已停用，不能安排新教学班");
        }
    }

    private Offering requireOffering(Long id) {
        Offering offering = offeringMapper.findById(id);
        if (offering == null) {
            throw new BusinessException("教学班不存在或已被移除");
        }
        return offering;
    }

    private String code(String raw) {
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
