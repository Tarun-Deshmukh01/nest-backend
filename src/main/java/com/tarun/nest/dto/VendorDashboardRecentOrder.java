package com.tarun.nest.dto;

import com.tarun.nest.enums.OrderStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class VendorDashboardRecentOrder {
    private Long orderId;
    private String orderNumber;
    private OrderStatus status;
    private BigDecimal totalAmount;
    private String createdAt;
    private List<VendorDashboardItem> items;
}
