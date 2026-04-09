package com.financeassistant.analytics.dto;

import java.math.BigDecimal;

public record NetWorthPoint(int year, int month, BigDecimal netWorth) {}
