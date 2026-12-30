package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.GradeAttempt;
import com.zhiji.gradeflow.vo.GradeAttemptView;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface GradeAttemptMapper {
    List<GradeAttemptView> findByEnrollmentId(@Param("enrollmentId") Long enrollmentId);

    List<GradeAttemptView> findByOfferingId(@Param("offeringId") Long offeringId);

    /** 管理端按当前页选课编号批量取补救尝试，避免逐行查询。 */
    List<GradeAttemptView> findByEnrollmentIds(@Param("enrollmentIds") List<Long> enrollmentIds);

    int insert(GradeAttempt attempt);
}
