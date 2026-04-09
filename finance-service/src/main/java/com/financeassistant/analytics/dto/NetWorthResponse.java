package com.financeassistant.analytics.dto;

import java.math.BigDecimal;
import java.util.List;

public record NetWorthResponse(List<NetWorthPoint> data, BigDecimal currentNetWorth) {}
