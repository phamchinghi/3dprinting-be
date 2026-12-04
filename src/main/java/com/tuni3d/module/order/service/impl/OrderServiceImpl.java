package com.tuni3d.module.order.service.impl;

import com.tuni3d.common.enums.OrderStatus;
import com.tuni3d.common.exception.AppException;
import com.tuni3d.common.exception.ErrorCode;
import com.tuni3d.common.response.PageResponse;
import com.tuni3d.module.order.dto.CreateOrderItemRequest;
import com.tuni3d.module.order.dto.CreateOrderRequest;
import com.tuni3d.module.order.dto.CreateOrderShippingRequest;
import com.tuni3d.module.order.dto.OrderResponse;
import com.tuni3d.module.order.entity.Order;
import com.tuni3d.module.order.entity.OrderItem;
import com.tuni3d.module.order.entity.OrderShipping;
import com.tuni3d.module.order.event.OrderPlacedEvent;
import com.tuni3d.module.order.mapper.OrderMapper;
import com.tuni3d.module.order.repository.OrderRepository;
import com.tuni3d.module.order.service.OrderService;
import org.springframework.context.ApplicationEventPublisher;
import com.tuni3d.module.product.entity.Product;
import com.tuni3d.module.product.repository.ProductRepository;
import com.tuni3d.module.user.entity.User;
import com.tuni3d.module.user.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

    private static final long SHIPPING_FEE = 30_000L;          // flat 30k VND (FE đồng bộ)
    private static final String NUMBER_ALPHABET = "0123456789ABCDEFGHJKLMNPQRSTUVWXYZ"; // bỏ I, O cho dễ đọc
    private static final SecureRandom RNG = new SecureRandom();
    private static final DateTimeFormatter ORDER_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher events;

    // ── Create ───────────────────────────────────────────────────────────────

    @Override
    public OrderResponse create(UUID userId, CreateOrderRequest request) {
        // VALIDATE — items (mặc dù DTO đã @NotEmpty, double-check)
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new AppException(ErrorCode.ORDER_EMPTY_ITEMS);
        }

        // INITIALIZE — load user (nullable for guest)
        User user = null;
        if (userId != null) {
            user = userRepository.findById(userId)
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        }

        // INITIALIZE — load + validate từng product, build snapshot list
        List<OrderItem> orderItems = new ArrayList<>();
        long subtotal = 0;
        for (CreateOrderItemRequest line : request.getItems()) {
            Product product = productRepository.findById(line.getProductId())
                    .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));
            if (!product.isActive())  throw new AppException(ErrorCode.PRODUCT_NOT_FOUND);
            if (!product.isInStock()) throw new AppException(ErrorCode.PRODUCT_OUT_OF_STOCK);

            int qty = line.getQuantity();
            long unitPrice = product.getPrice();
            long lineTotal = unitPrice * qty;

            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setProductName(product.getName());
            // product.emoji đã bỏ ở V5 — đơn mới không snapshot emoji (FE fallback '📦')
            item.setQuantity(qty);
            item.setUnitPrice(unitPrice);
            item.setSubtotal(lineTotal);
            orderItems.add(item);

            subtotal += lineTotal;
        }

        // UPDATE — build aggregate
        long shippingFee = SHIPPING_FEE;
        long total       = subtotal + shippingFee;

        Order order = new Order();
        order.setOrderNumber(generateUniqueOrderNumber());
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : com.tuni3d.common.enums.PaymentMethod.COD);
        order.setSubtotal(subtotal);
        order.setShippingFee(shippingFee);
        order.setTotal(total);
        order.setNote(request.getNote());

        OrderShipping shipping = buildShipping(order, request.getShipping());
        order.setShipping(shipping);

        for (OrderItem it : orderItems) it.setOrder(order);
        order.getItems().addAll(orderItems);

        // COMMIT — cascade persist child entities (Order.shipping + Order.items)
        Order saved = orderRepository.save(order);
        OrderResponse response = orderMapper.toResponse(saved);
        // Publish event sau khi COMMIT thành công — listener WebSocket broadcast `/topic/orders`
        events.publishEvent(new OrderPlacedEvent(response));
        return response;
    }

    // ── User-scoped reads ────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> listMine(UUID userId, int page, int size) {
        Page<Order> p = orderRepository.findByUserIdOrderByCreatedAtDesc(
                userId,
                PageRequest.of(Math.max(0, page - 1), Math.max(1, size))
        );
        return PageResponse.from(p.map(orderMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getMine(UUID userId, UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        // VALIDATE — ownership
        if (order.getUser() == null || !order.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        return orderMapper.toResponse(order);
    }

    // ── Admin ────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> listAll(int page, int size, OrderStatus status,
                                               LocalDate fromDate, LocalDate toDate) {
        Specification<Order> spec = (root, q, cb) -> cb.conjunction();
        if (status != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        if (fromDate != null) {
            Instant from = fromDate.atStartOfDay(ZoneId.systemDefault()).toInstant();
            spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), from));
        }
        if (toDate != null) {
            Instant to = toDate.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
            spec = spec.and((root, q, cb) -> cb.lessThan(root.get("createdAt"), to));
        }
        // Workaround: nếu spec rỗng → wrap thành conjunction để JpaSpec không return null
        final Specification<Order> finalSpec = spec;
        Page<Order> p = orderRepository.findAll(
                (Specification<Order>) (root, q, cb) -> {
                    Predicate pred = finalSpec.toPredicate(root, q, cb);
                    return pred != null ? pred : cb.conjunction();
                },
                PageRequest.of(Math.max(0, page - 1), Math.max(1, size),
                        Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PageResponse.from(p.map(orderMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getById(UUID id) {
        return orderMapper.toResponse(orderRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND)));
    }

    @Override
    public OrderResponse updateStatus(UUID id, OrderStatus newStatus) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        // VALIDATE — không cho transition từ DELIVERED hoặc CANCELLED ngược lại
        OrderStatus current = order.getStatus();
        if (current == OrderStatus.DELIVERED || current == OrderStatus.CANCELLED) {
            if (current != newStatus) {
                throw new AppException(ErrorCode.INVALID_ORDER_STATUS_TRANSITION);
            }
        }
        order.setStatus(newStatus);
        return orderMapper.toResponse(orderRepository.save(order));
    }

    @Override
    public void delete(UUID id) {
        if (!orderRepository.existsById(id)) {
            throw new AppException(ErrorCode.ORDER_NOT_FOUND);
        }
        // CASCADE: order_shipping (CASCADE), order_items (CASCADE) — DDL đã handle
        orderRepository.deleteById(id);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private OrderShipping buildShipping(Order order, CreateOrderShippingRequest req) {
        OrderShipping s = new OrderShipping();
        s.setOrder(order);
        s.setFirstName(req.getFirstName());
        s.setLastName(req.getLastName());
        s.setEmail(req.getEmail());
        s.setPhone(req.getPhone());
        s.setAddress(req.getAddress());
        s.setDistrict(req.getDistrict());
        s.setProvince(req.getProvince());
        return s;
    }

    /** Format: TINI-yyyyMMdd-XXXXXX (6 random chars) — unique-loop, max 5 tries */
    private String generateUniqueOrderNumber() {
        String date = ORDER_DATE_FMT.format(LocalDate.now());
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder sb = new StringBuilder("TINI-").append(date).append('-');
            for (int i = 0; i < 6; i++) {
                sb.append(NUMBER_ALPHABET.charAt(RNG.nextInt(NUMBER_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (!orderRepository.existsByOrderNumber(candidate)) return candidate;
        }
        throw new AppException(ErrorCode.INTERNAL_ERROR);
    }
}
