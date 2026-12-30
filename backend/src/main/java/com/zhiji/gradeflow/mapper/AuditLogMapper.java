package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.GradeAuditLog;
import com.zhiji.gradeflow.vo.AuditLogRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface AuditLogMapper {
    int insert(GradeAuditLog log);

    List<AuditLogRow> findLogsByOfferingId(@Param("offeringId") Long offeringId);

    List<AuditLogRow> findRecentLogs(@Param("limit") int limit);

    List<AuditLogRow> findPage(@Param("keyword") String keyword, @Param("action") String action,
                               @Param("offset") int offset, @Param("size") int size);

    long countPage(@Param("keyword") String keyword, @Param("action") String action);
}
