package com.tarun.nest.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class VendorCustomerResponse {
    private Long customerId;
    private String name;
    private String email;
    private String mobileNumber;
    private Integer orderCount;
    private Integer productCount;
    private BigDecimal totalSpent;
    private List<VendorProductPurchaseResponse> products;
}
