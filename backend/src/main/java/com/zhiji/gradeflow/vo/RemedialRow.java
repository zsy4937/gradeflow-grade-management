package com.zhiji.gradeflow.vo;

import java.util.List;

public record RemedialRow(GradeRow grade, GradeOutcome outcome, List<GradeAttemptView> attempts) {
}
