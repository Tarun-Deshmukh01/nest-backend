package com.tarun.nest.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class VendorDashboardResponse {
    private String currency;
    private VendorDashboardSummary summary;
    private List<VendorDashboardRecentOrder> recentOrders;
}
