package com.tuni3d.module.dashboard.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DashboardStatsResponse {

    private long totalOrders;          // tất cả status
    private long pendingOrders;        // status = PENDING
    private long totalRevenue;         // SUM(total) trừ CANCELLED
    private long totalUsers;           // tất cả users
    private long totalProducts;        // chỉ active products (chấp nhận inactive không tính)
    private long totalBlogPosts;       // tất cả posts (draft + published)
    private long publishedBlogPosts;   // chỉ published
}
