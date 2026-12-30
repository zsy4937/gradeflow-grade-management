package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.Semester;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SemesterMapper {
    List<Semester> findAll();

    Semester findById(@Param("id") Long id);

    Semester findCurrent();

    Semester findByName(@Param("name") String name);

    int insert(Semester semester);

    int update(Semester semester);

    int deleteById(@Param("id") Long id);

    int clearCurrent();

    long countOfferings(@Param("id") Long id);
}
