package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.Grade;
import com.zhiji.gradeflow.vo.GradeRow;
import com.zhiji.gradeflow.vo.StudentGradeBase;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface GradeMapper {
    Grade findById(@Param("id") Long id);

    Grade findByEnrollmentId(@Param("enrollmentId") Long enrollmentId);

    GradeRow findRowByEnrollmentId(@Param("enrollmentId") Long enrollmentId);

    List<GradeRow> findRowsByOfferingId(@Param("offeringId") Long offeringId);

    List<StudentGradeBase> findPublishedByStudent(@Param("userId") Long userId, @Param("semesterId") Long semesterId);

    int countByOfferingId(@Param("offeringId") Long offeringId);

    int insert(Grade grade);

    int update(Grade grade);

    int updateComputed(Grade grade);
}
