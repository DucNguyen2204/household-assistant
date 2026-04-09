package com.financeassistant.analytics.dto;

import java.util.List;

public record CategoryBreakdownResponse(
        int year,
        int month,
        List<CategorySlice> income,
        List<CategorySlice> expense
) {}
