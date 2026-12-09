package com.tarun.nest.dto;

public class AdminDashboardStatsResponse {

    private long totalProducts;
    private long totalVendors;
    private long totalCustomers;

    public AdminDashboardStatsResponse(long totalProducts, long totalVendors, long totalCustomers) {
        this.totalProducts = totalProducts;
        this.totalVendors = totalVendors;
        this.totalCustomers = totalCustomers;
    }

    public long getTotalProducts() {
        return totalProducts;
    }

    public void setTotalProducts(long totalProducts) {
        this.totalProducts = totalProducts;
    }

    public long getTotalVendors() {
        return totalVendors;
    }

    public void setTotalVendors(long totalVendors) {
        this.totalVendors = totalVendors;
    }

    public long getTotalCustomers() {
        return totalCustomers;
    }

    public void setTotalCustomers(long totalCustomers) {
        this.totalCustomers = totalCustomers;
    }
}