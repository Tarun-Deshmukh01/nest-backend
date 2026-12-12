package com.tarun.nest.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminCustomersResponse {

    private long totalCustomers;

    private long totalOrders;

    private long returningCustomers;

    private BigDecimal averageOrders;

    private List<CustomerResponse> customers;
}