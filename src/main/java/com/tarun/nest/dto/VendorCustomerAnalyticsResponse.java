package com.tarun.nest.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class VendorCustomerAnalyticsResponse {
    private Long vendorId;
    private Integer totalCustomers;
    private Integer totalOrders;
    private Integer returningCustomers;
    private BigDecimal averageOrders;
    private List<VendorCustomerResponse> customers;
}
