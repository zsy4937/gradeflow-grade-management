package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.Student;
import com.zhiji.gradeflow.vo.StudentRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface StudentMapper {
    List<StudentRow> findPage(@Param("keyword") String keyword, @Param("classId") Long classId,
                              @Param("status") String status, @Param("offset") int offset, @Param("size") int size);

    long count(@Param("keyword") String keyword, @Param("classId") Long classId, @Param("status") String status);

    StudentRow findRowById(@Param("id") Long id);

    StudentRow findRowByUserId(@Param("userId") Long userId);

    Student findById(@Param("id") Long id);

    Student findByUserId(@Param("userId") Long userId);

    Student findByStudentNo(@Param("studentNo") String studentNo);

    List<StudentRow> findPending(@Param("limit") int limit);

    List<Long> findActiveIdsByClass(@Param("classId") Long classId);

    int insert(Student student);

    int update(Student student);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    int updateContact(@Param("id") Long id, @Param("name") String name,
                      @Param("phone") String phone, @Param("email") String email);
}
