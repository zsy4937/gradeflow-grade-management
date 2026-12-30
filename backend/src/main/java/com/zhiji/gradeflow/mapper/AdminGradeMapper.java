package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.vo.AdminGradeBase;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface AdminGradeMapper {
    /**
     * 管理端只读查询全部选课及初修成绩，可按学生/课程/班级/教师检索，不影响任何业务数据。
     */
    List<AdminGradeBase> findRows(@Param("keyword") String keyword,
                                  @Param("semesterId") Long semesterId,
                                  @Param("offeringId") Long offeringId,
                                  @Param("status") String status);
}
