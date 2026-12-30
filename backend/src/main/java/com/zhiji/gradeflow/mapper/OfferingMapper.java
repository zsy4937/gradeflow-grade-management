package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.Offering;
import com.zhiji.gradeflow.vo.OfferingRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface OfferingMapper {
    List<OfferingRow> findRows(@Param("keyword") String keyword, @Param("semesterId") Long semesterId,
                               @Param("teacherId") Long teacherId, @Param("status") String status,
                               @Param("offset") int offset, @Param("size") int size);

    long countRows(@Param("keyword") String keyword, @Param("semesterId") Long semesterId,
                   @Param("teacherId") Long teacherId, @Param("status") String status);

    OfferingRow findRowById(@Param("id") Long id);

    Offering findById(@Param("id") Long id);

    Offering findByCode(@Param("code") String code);

    List<Long> findDraftIdsByClass(@Param("classId") Long classId);

    long countOfferingsByClass(@Param("classId") Long classId);

    int insert(Offering offering);

    int update(Offering offering);

    int deleteById(@Param("id") Long id);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    int updateWeights(@Param("id") Long id, @Param("usualWeight") java.math.BigDecimal usualWeight,
                      @Param("examWeight") java.math.BigDecimal examWeight);

    List<Long> findClassIds(@Param("offeringId") Long offeringId);

    int deleteOfferingClasses(@Param("offeringId") Long offeringId);

    int insertOfferingClass(@Param("offeringId") Long offeringId, @Param("classId") Long classId);
}
