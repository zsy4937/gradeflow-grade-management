package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.Teacher;
import com.zhiji.gradeflow.vo.TeacherRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TeacherMapper {
    List<TeacherRow> findPage(@Param("keyword") String keyword, @Param("department") String department,
                              @Param("status") String status, @Param("offset") int offset, @Param("size") int size);

    long count(@Param("keyword") String keyword, @Param("department") String department, @Param("status") String status);

    TeacherRow findRowById(@Param("id") Long id);

    TeacherRow findRowByUserId(@Param("userId") Long userId);

    Teacher findById(@Param("id") Long id);

    Teacher findByUserId(@Param("userId") Long userId);

    Teacher findByTeacherNo(@Param("teacherNo") String teacherNo);

    List<TeacherRow> findAllRows();

    List<String> findDepartments();

    int insert(Teacher teacher);

    int update(Teacher teacher);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    int updateContact(@Param("id") Long id, @Param("name") String name,
                      @Param("phone") String phone, @Param("email") String email);
}
