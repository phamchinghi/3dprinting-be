package com.tini3d.module.dashboard.service.impl;

import com.tini3d.common.enums.OrderStatus;
import com.tini3d.module.blog.repository.BlogPostRepository;
import com.tini3d.module.dashboard.dto.DashboardStatsResponse;
import com.tini3d.module.dashboard.service.DashboardService;
import com.tini3d.module.order.dto.OrderResponse;
import com.tini3d.module.order.mapper.OrderMapper;
import com.tini3d.module.order.repository.OrderRepository;
import com.tini3d.module.product.repository.ProductRepository;
import com.tini3d.module.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final OrderRepository    orderRepository;
    private final UserRepository     userRepository;
    private final ProductRepository  productRepository;
    private final BlogPostRepository blogPostRepository;
    private final OrderMapper        orderMapper;

    @Override
    public DashboardStatsResponse getStats() {
        return DashboardStatsResponse.builder()
                .totalOrders(orderRepository.count())
                .pendingOrders(orderRepository.countByStatus(OrderStatus.PENDING))
                .totalRevenue(orderRepository.sumRevenue())
                .totalUsers(userRepository.count())
                .totalProducts(productRepository.countByIsActiveTrue())
                .totalBlogPosts(blogPostRepository.count())
                .publishedBlogPosts(blogPostRepository.countByIsPublishedTrue())
                .build();
    }

    @Override
    public List<OrderResponse> getRecentOrders(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));   // clamp 1-50 để né abuse
        return orderRepository.findAll(
                        PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"))
                ).getContent().stream()
                .map(orderMapper::toResponse)
                .toList();
    }

    @Override
    public Map<OrderStatus, Long> getOrdersByStatus() {
        // EnumMap để đảm bảo thứ tự enum và đầy đủ tất cả 5 status (kể cả 0 đơn).
        Map<OrderStatus, Long> result = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) {
            result.put(s, orderRepository.countByStatus(s));
        }
        return result;
    }
}
