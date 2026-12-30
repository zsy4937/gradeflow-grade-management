package com.zhiji.gradeflow.vo;

import java.util.List;

public record RemedialSheet(OfferingRow offering, List<RemedialRow> rows, RemedialStats stats) {
}
