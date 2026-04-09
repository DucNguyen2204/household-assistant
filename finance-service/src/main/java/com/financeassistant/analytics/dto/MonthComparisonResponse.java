package com.financeassistant.analytics.dto;

import java.util.List;

public record MonthComparisonResponse(
        MonthlySummaryResponse current,
        MonthlySummaryResponse previous,
        List<CategoryDelta> categoryDeltas
) {}
