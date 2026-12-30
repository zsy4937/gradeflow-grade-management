package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.GradeAttempt;
import com.zhiji.gradeflow.vo.GradeAttemptView;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface GradeAttemptMapper {
    List<GradeAttemptView> findByEnrollmentId(@Param("enrollmentId") Long enrollmentId);

    List<GradeAttemptView> findByOfferingId(@Param("offeringId") Long offeringId);

    int insert(GradeAttempt attempt);
}
