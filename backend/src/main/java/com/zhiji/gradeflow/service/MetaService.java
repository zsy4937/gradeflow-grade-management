package com.zhiji.gradeflow.service;

import com.zhiji.gradeflow.mapper.ClassMapper;
import com.zhiji.gradeflow.mapper.CourseMapper;
import com.zhiji.gradeflow.mapper.MajorMapper;
import com.zhiji.gradeflow.mapper.SemesterMapper;
import com.zhiji.gradeflow.mapper.TeacherMapper;
import com.zhiji.gradeflow.vo.MetaOptions;
import com.zhiji.gradeflow.vo.RegistrationOptions;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MetaService {
    private static final List<String> CATEGORIES = List.of("公共必修", "公共选修", "专业必修", "专业选修", "实践教学");
    private final MajorMapper majorMapper;
    private final ClassMapper classMapper;
    private final SemesterMapper semesterMapper;
    private final CourseMapper courseMapper;
    private final TeacherMapper teacherMapper;

    public MetaService(MajorMapper majorMapper, ClassMapper classMapper, SemesterMapper semesterMapper,
                       CourseMapper courseMapper, TeacherMapper teacherMapper) {
        this.majorMapper = majorMapper;
        this.classMapper = classMapper;
        this.semesterMapper = semesterMapper;
        this.courseMapper = courseMapper;
        this.teacherMapper = teacherMapper;
    }

    public RegistrationOptions registrationOptions() {
        return new RegistrationOptions(majorMapper.findAll(null), classMapper.findAllOptions(),
                courseMapper.findAllRows().size());
    }

    public MetaOptions options() {
        return new MetaOptions(
                majorMapper.findAll(null),
                classMapper.findAllOptions(),
                semesterMapper.findAll(),
                courseMapper.findAllRows(),
                teacherMapper.findAllRows(),
                teacherMapper.findDepartments(),
                CATEGORIES
        );
    }
}
