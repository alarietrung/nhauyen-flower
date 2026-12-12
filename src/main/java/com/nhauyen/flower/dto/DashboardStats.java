package com.nhauyen.flower.dto;

import java.math.BigDecimal;

public record DashboardStats(
        long productCount,
        long categoryCount,
        long orderCount,
        long pendingOrderCount,
        BigDecimal totalRevenue
) {}
