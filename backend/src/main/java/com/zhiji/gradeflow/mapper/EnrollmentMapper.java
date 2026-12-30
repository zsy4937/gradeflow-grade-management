package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.Enrollment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface EnrollmentMapper {
    Enrollment findById(@Param("id") Long id);

    Enrollment findByOfferingAndStudent(@Param("offeringId") Long offeringId, @Param("studentId") Long studentId);

    List<Long> findStudentIdsByOffering(@Param("offeringId") Long offeringId);

    int countByOfferingId(@Param("offeringId") Long offeringId);

    int countByOfferingAndStudent(@Param("offeringId") Long offeringId, @Param("studentId") Long studentId);

    int insert(Enrollment enrollment);

    int deleteByOfferingId(@Param("offeringId") Long offeringId);

    List<Long> findDeletableDraftIdsByStudent(@Param("studentId") Long studentId);

    int deleteById(@Param("id") Long id);
}
