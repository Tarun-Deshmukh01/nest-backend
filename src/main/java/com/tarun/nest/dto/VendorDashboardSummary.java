package com.tarun.nest.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class VendorDashboardSummary {
    private BigDecimal totalSales;
    private BigDecimal salesChangePercent;
    private long totalOrders;
    private long ordersToday;
    private long totalCustomers;
    private long newCustomers;
    private BigDecimal totalRevenue;
    private BigDecimal revenueThisMonth;
}
