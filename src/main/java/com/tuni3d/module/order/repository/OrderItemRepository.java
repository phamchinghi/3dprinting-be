package com.tuni3d.module.order.repository;

import com.tuni3d.module.order.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {

    /**
     * True nếu user từng mua product này qua 1 đơn đã DELIVERED — điều kiện để được
     * viết review (module review, không phải order).
     */
    @Query("""
            SELECT COUNT(oi) > 0 FROM OrderItem oi
             WHERE oi.product.id = :productId
               AND oi.order.user.id = :userId
               AND oi.order.status = com.tuni3d.common.enums.OrderStatus.DELIVERED
            """)
    boolean existsDeliveredPurchase(@Param("productId") UUID productId, @Param("userId") UUID userId);
}
