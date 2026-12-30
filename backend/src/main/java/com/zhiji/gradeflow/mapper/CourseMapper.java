package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.Course;
import com.zhiji.gradeflow.vo.CourseRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CourseMapper {
    List<CourseRow> findPage(@Param("keyword") String keyword, @Param("category") String category,
                             @Param("offset") int offset, @Param("size") int size);

    long count(@Param("keyword") String keyword, @Param("category") String category);

    List<CourseRow> findAllRows();

    CourseRow findRowById(@Param("id") Long id);

    Course findById(@Param("id") Long id);

    Course findByCode(@Param("code") String code);

    int insert(Course course);

    int update(Course course);

    int deleteById(@Param("id") Long id);

    long countOfferings(@Param("id") Long id);
}
