package com.tini3d.module.order.mapper;

import com.tini3d.module.order.dto.OrderItemResponse;
import com.tini3d.module.order.dto.OrderResponse;
import com.tini3d.module.order.dto.OrderShippingResponse;
import com.tini3d.module.order.entity.Order;
import com.tini3d.module.order.entity.OrderItem;
import com.tini3d.module.order.entity.OrderShipping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "userId",   source = "user.id")
    @Mapping(target = "shipping", source = "shipping", qualifiedByName = "shippingToResponse")
    @Mapping(target = "items",    source = "items",    qualifiedByName = "itemsToResponse")
    OrderResponse toResponse(Order order);

    @Named("shippingToResponse")
    default OrderShippingResponse shippingToResponse(OrderShipping shipping) {
        if (shipping == null) return null;
        return OrderShippingResponse.builder()
                .firstName(shipping.getFirstName())
                .lastName(shipping.getLastName())
                .email(shipping.getEmail())
                .phone(shipping.getPhone())
                .address(shipping.getAddress())
                .district(shipping.getDistrict())
                .province(shipping.getProvince())
                .build();
    }

    @Named("itemsToResponse")
    default List<OrderItemResponse> itemsToResponse(List<OrderItem> items) {
        if (items == null) return List.of();
        return items.stream()
                .map(it -> OrderItemResponse.builder()
                        .id(it.getId())
                        .productId(it.getProduct() != null ? it.getProduct().getId() : null)
                        .productName(it.getProductName())
                        .productEmoji(it.getProductEmoji())
                        .quantity(it.getQuantity())
                        .unitPrice(it.getUnitPrice())
                        .subtotal(it.getSubtotal())
                        .build())
                .toList();
    }
}
