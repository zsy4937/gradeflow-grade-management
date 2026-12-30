package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.ClassGroup;
import com.zhiji.gradeflow.vo.ClassOption;
import com.zhiji.gradeflow.vo.ClassRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ClassMapper {
    List<ClassRow> findAll(@Param("keyword") String keyword, @Param("majorId") Long majorId);

    List<ClassOption> findAllOptions();

    ClassRow findRowById(@Param("id") Long id);

    ClassGroup findById(@Param("id") Long id);

    ClassGroup findByMajorAndName(@Param("majorId") Long majorId, @Param("name") String name);

    int insert(ClassGroup group);

    int update(ClassGroup group);

    int deleteById(@Param("id") Long id);

    long countStudents(@Param("id") Long id);
}
