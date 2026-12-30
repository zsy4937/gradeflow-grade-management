package com.zhiji.gradeflow.vo;

import java.util.List;

public record GradeSheet(
        OfferingRow offering,
        List<GradeRow> rows,
        GradeStats stats,
        List<AuditLogRow> logs
) {
}
