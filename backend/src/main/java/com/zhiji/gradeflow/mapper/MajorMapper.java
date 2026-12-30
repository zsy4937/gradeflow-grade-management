package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.Major;
import com.zhiji.gradeflow.vo.MajorRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface MajorMapper {
    List<MajorRow> findAll(@Param("keyword") String keyword);

    MajorRow findRowById(@Param("id") Long id);

    Major findById(@Param("id") Long id);

    Major findByCode(@Param("code") String code);

    int insert(Major major);

    int update(Major major);

    int deleteById(@Param("id") Long id);

    long countClasses(@Param("id") Long id);

    long countStudents(@Param("id") Long id);
}
