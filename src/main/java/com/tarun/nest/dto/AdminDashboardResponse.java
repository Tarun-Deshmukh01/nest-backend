package com.tarun.nest.dto;

public class AdminDashboardResponse {

    private long totalVendors;
    private long pendingRequests;
    private long approvedVendors;
    private long declinedVendors;

    public AdminDashboardResponse(long totalVendors, long pendingRequests, long approvedVendors, long declinedVendors) {
        this.totalVendors = totalVendors;
        this.pendingRequests = pendingRequests;
        this.approvedVendors = approvedVendors;
        this.declinedVendors = declinedVendors;
    }

    public long getTotalVendors() {
        return totalVendors;
    }

    public void setTotalVendors(long totalVendors) {
        this.totalVendors = totalVendors;
    }

    public long getPendingRequests() {
        return pendingRequests;
    }

    public void setPendingRequests(long pendingRequests) {
        this.pendingRequests = pendingRequests;
    }

    public long getApprovedVendors() {
        return approvedVendors;
    }

    public void setApprovedVendors(long approvedVendors) {
        this.approvedVendors = approvedVendors;
    }

    public long getDeclinedVendors() {
        return declinedVendors;
    }

    public void setDeclinedVendors(long declinedVendors) {
        this.declinedVendors = declinedVendors;
    }
}