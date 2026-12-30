package com.zhiji.gradeflow.vo;

public record RemedialStats(
        int total,
        int regularPassed,
        int makeupPending,
        int makeupPassed,
        int retakePending,
        int retakePassed
) {
}
