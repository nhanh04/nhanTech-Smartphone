package com.nhantech.store.order.internal;

import com.nhantech.store.audit.AuditCommand;
import com.nhantech.store.audit.AuditService;
import com.nhantech.store.cart.CartDtos.CartDto;
import com.nhantech.store.cart.CartDtos.CartItemDto;
import com.nhantech.store.cart.CartService;
import com.nhantech.store.catalog.CatalogDtos.VariantLookupDto;
import com.nhantech.store.catalog.CatalogQueryService;
import com.nhantech.store.catalog.ProductStatus;
import com.nhantech.store.catalog.VariantStatus;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.common.security.AuthPrincipal;
import com.nhantech.store.common.security.SecurityUtils;
import com.nhantech.store.inventory.InventoryDtos.AdjustStockRequest;
import com.nhantech.store.inventory.InventoryDtos.StockReservationLine;
import com.nhantech.store.inventory.InventoryService;
import com.nhantech.store.inventory.MovementType;
import com.nhantech.store.order.AdminOrderService;
import com.nhantech.store.order.OrderCancelledEvent;
import com.nhantech.store.order.OrderDtos.AdminUpdateOrderStatusRequest;
import com.nhantech.store.order.OrderDtos.CreateOrderRequest;
import com.nhantech.store.order.OrderDtos.OrderDetailDto;
import com.nhantech.store.order.OrderDtos.OrderItemDto;
import com.nhantech.store.order.OrderDtos.OrderPaymentView;
import com.nhantech.store.order.OrderDtos.OrderStatusHistoryDto;
import com.nhantech.store.order.OrderDtos.OrderSummaryDto;
import com.nhantech.store.order.OrderDtos.ShippingAddressSnapshot;
import com.nhantech.store.order.OrderPaidEvent;
import com.nhantech.store.order.OrderPaymentPort;
import com.nhantech.store.order.OrderService;
import com.nhantech.store.order.OrderStatus;
import com.nhantech.store.order.PaymentMethod;
import com.nhantech.store.order.PaymentStatus;
import com.nhantech.store.order.ShippingMethod;
import com.nhantech.store.user.AddressDtos.AddressDto;
import com.nhantech.store.user.AddressService;
import com.nhantech.store.user.UserAccessService;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
class OrderServiceImpl implements OrderService, OrderPaymentPort, AdminOrderService {

    private static final Set<OrderStatus> CANCELLABLE_STATUSES = Set.of(
        OrderStatus.PENDING,
        OrderStatus.CONFIRMED,
        OrderStatus.PROCESSING
    );

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_ADMIN_TRANSITIONS = Map.of(
        OrderStatus.PENDING, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
        OrderStatus.CONFIRMED, Set.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
        OrderStatus.PROCESSING, Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
        OrderStatus.SHIPPED, Set.of(OrderStatus.DELIVERED, OrderStatus.DELIVERY_FAILED),
        OrderStatus.DELIVERY_FAILED, Set.of(OrderStatus.SHIPPED, OrderStatus.RETURNED),
        OrderStatus.DELIVERED, Set.of(OrderStatus.COMPLETED)
    );

    private static final DateTimeFormatter CODE_DATE =
        DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final CartService cartService;
    private final CatalogQueryService catalogQueryService;
    private final InventoryService inventoryService;
    private final AddressService addressService;
    private final UserAccessService userAccessService;
    private final OrderEmailService orderEmailService;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    private final int reservationMinutes;
    private final BigDecimal standardShippingFee;
    private final BigDecimal freeShippingThreshold;
    private final BigDecimal expressShippingFee;

    OrderServiceImpl(
        OrderRepository orderRepository,
        OrderItemRepository orderItemRepository,
        OrderStatusHistoryRepository historyRepository,
        CartService cartService,
        CatalogQueryService catalogQueryService,
        InventoryService inventoryService,
        AddressService addressService,
        UserAccessService userAccessService,
        OrderEmailService orderEmailService,
        AuditService auditService,
        ApplicationEventPublisher eventPublisher,
        @Value("${app.order.reservation-minutes:15}") int reservationMinutes,
        @Value("${app.order.standard-shipping-fee:30000}") BigDecimal standardShippingFee,
        @Value("${app.order.free-shipping-threshold:2000000}") BigDecimal freeShippingThreshold,
        @Value("${app.order.express-shipping-fee:50000}") BigDecimal expressShippingFee
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.historyRepository = historyRepository;
        this.cartService = cartService;
        this.catalogQueryService = catalogQueryService;
        this.inventoryService = inventoryService;
        this.addressService = addressService;
        this.userAccessService = userAccessService;
        this.orderEmailService = orderEmailService;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
        this.reservationMinutes = reservationMinutes;
        this.standardShippingFee = standardShippingFee;
        this.freeShippingThreshold = freeShippingThreshold;
        this.expressShippingFee = expressShippingFee;
    }

    @Override
    @Transactional
    public OrderDetailDto checkoutFromCart(
        Long userId,
        CreateOrderRequest request,
        String headerIdempotencyKey,
        String clientIp
    ) {
        String idempotencyKey = resolveIdempotencyKey(headerIdempotencyKey, request.idempotencyKey());
        Optional<OrderEntity> existing = orderRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            return toDetailDto(existing.get());
        }

        AddressDto address = addressService.findAddressOwnedByUser(userId, request.addressId())
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy địa chỉ giao hàng"));

        CartDto cart = cartService.getMyCart(userId);
        if (cart.items().isEmpty()) {
            throw new AppException(ErrorCode.EMPTY_CART);
        }

        List<Long> variantIds = cart.items().stream().map(CartItemDto::variantId).toList();
        Map<Long, VariantLookupDto> latestVariants = catalogQueryService.findVariantsByIds(variantIds);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItemDto item : cart.items()) {
            VariantLookupDto variant = latestVariants.get(item.variantId());
            if (variant == null
                || variant.productStatus() != ProductStatus.PUBLISHED
                || variant.variantStatus() != VariantStatus.ACTIVE) {
                throw new AppException(
                    ErrorCode.PRODUCT_NOT_AVAILABLE,
                    "Sản phẩm \"" + item.productName() + "\" hiện không còn bán"
                );
            }
            BigDecimal lineTotal = variant.price().multiply(BigDecimal.valueOf(item.quantity()));
            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal shippingFee = calculateShippingFee(request.shippingMethod(), subtotal);
        BigDecimal totalAmount = subtotal.add(shippingFee);

        String orderCode = generateOrderCode();
        List<StockReservationLine> reservationLines = cart.items().stream()
            .map(i -> new StockReservationLine(i.variantId(), i.quantity()))
            .toList();
        inventoryService.reserveStock(
            reservationLines,
            "ORDER",
            orderCode,
            "Giữ hàng cho đơn " + orderCode
        );

        OrderEntity order = new OrderEntity();
        order.setOrderCode(orderCode);
        order.setUserId(userId);
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentMethod(request.paymentMethod());
        order.setPaymentStatus(request.paymentMethod() == PaymentMethod.COD
            ? PaymentStatus.UNPAID
            : PaymentStatus.PENDING);
        order.setShippingMethod(request.shippingMethod());
        order.setSubtotalAmount(subtotal);
        order.setShippingFee(shippingFee);
        order.setTotalAmount(totalAmount);
        order.setIdempotencyKey(idempotencyKey);
        order.setShippingRecipientName(address.recipientName());
        order.setShippingPhone(address.phone());
        order.setShippingProvince(address.province());
        order.setShippingDistrict(address.district());
        order.setShippingWard(address.ward());
        order.setShippingStreetLine(address.streetLine());
        order.setCustomerNote(StringUtils.hasText(request.customerNote()) ? request.customerNote().trim() : null);
        if (request.paymentMethod() == PaymentMethod.VNPAY) {
            order.setReservationExpiresAt(Instant.now().plus(reservationMinutes, ChronoUnit.MINUTES));
        }

        OrderEntity savedOrder = orderRepository.save(order);

        for (CartItemDto item : cart.items()) {
            VariantLookupDto v = latestVariants.get(item.variantId());
            BigDecimal lineTotal = v.price().multiply(BigDecimal.valueOf(item.quantity()));

            OrderItemEntity orderItem = new OrderItemEntity();
            orderItem.setOrderId(savedOrder.getId());
            orderItem.setProductId(v.productId());
            orderItem.setVariantId(v.variantId());
            orderItem.setProductName(v.productName());
            orderItem.setVariantName(v.variantName());
            orderItem.setSku(v.sku());
            orderItem.setUnitPrice(v.price());
            orderItem.setQuantity(item.quantity());
            orderItem.setLineTotal(lineTotal);
            orderItemRepository.save(orderItem);
        }

        AuthPrincipal actor = SecurityUtils.currentPrincipal().orElse(null);
        recordHistory(
            savedOrder.getId(),
            null,
            OrderStatus.PENDING,
            "Khởi tạo đơn hàng (" + request.paymentMethod() + ")",
            userId,
            actor != null ? actor.email() : null
        );

        cartService.clearCart(userId);

        auditService.record(AuditCommand.success(
            userId,
            actor != null ? actor.email() : null,
            "ORDER_CREATED",
            "ORDER",
            savedOrder.getOrderCode(),
            "total=" + totalAmount + ", paymentMethod=" + request.paymentMethod(),
            clientIp
        ));

        userAccessService.findAuthById(userId)
            .ifPresent(u -> orderEmailService.sendOrderConfirmation(u.email(), savedOrder));

        return toDetailDto(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryDto> listMyOrders(Long userId, Pageable pageable) {
        return toSummaryPage(orderRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryDto> listOrders(
        OrderStatus status,
        PaymentStatus paymentStatus,
        String keyword,
        Pageable pageable
    ) {
        Specification<OrderEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (paymentStatus != null) {
                predicates.add(cb.equal(root.get("paymentStatus"), paymentStatus));
            }
            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("orderCode")), pattern),
                    cb.like(cb.lower(root.get("shippingRecipientName")), pattern),
                    cb.like(cb.lower(root.get("shippingPhone")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return toSummaryPage(orderRepository.findAll(spec, pageable));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDetailDto getOrder(Long orderId) {
        OrderEntity order = orderRepository.findById(orderId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn hàng"));
        return toDetailDto(order);
    }

    @Override
    @Transactional
    public OrderDetailDto updateOrderStatus(
        Long orderId,
        AdminUpdateOrderStatusRequest request,
        String clientIp
    ) {
        OrderEntity order = orderRepository.findById(orderId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn hàng"));

        OrderStatus fromStatus = order.getStatus();
        OrderStatus toStatus = request.targetStatus();
        Set<OrderStatus> allowedTargets = ALLOWED_ADMIN_TRANSITIONS.getOrDefault(fromStatus, Set.of());
        if (!allowedTargets.contains(toStatus)) {
            throw new AppException(
                ErrorCode.ORDER_INVALID_TRANSITION,
                "Không thể chuyển đơn hàng từ trạng thái " + fromStatus + " sang " + toStatus
            );
        }

        String note = StringUtils.hasText(request.note())
            ? request.note().trim()
            : defaultTransitionNote(toStatus);

        if (toStatus == OrderStatus.CONFIRMED) {
            if (order.getPaymentMethod() == PaymentMethod.VNPAY
                && order.getPaymentStatus() != PaymentStatus.PAID) {
                throw new AppException(
                    ErrorCode.PAYMENT_INVALID_STATE,
                    "Đơn thanh toán VNPay chưa thanh toán thành công, chưa thể xác nhận"
                );
            }
            order.setReservationExpiresAt(null);
        } else if (toStatus == OrderStatus.SHIPPED) {
            String resolvedTracking = StringUtils.hasText(request.trackingCode())
                ? request.trackingCode().trim()
                : order.getTrackingCode();
            if (!StringUtils.hasText(resolvedTracking)) {
                throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Vui lòng nhập mã vận đơn khi bàn giao vận chuyển"
                );
            }
            order.setTrackingCode(resolvedTracking);
            if (StringUtils.hasText(request.carrierName())) {
                order.setCarrierName(request.carrierName().trim());
            } else if (!StringUtils.hasText(order.getCarrierName())) {
                order.setCarrierName("Giao hàng nội bộ nhanTech");
            }
            if (fromStatus != OrderStatus.DELIVERY_FAILED) {
                commitOrderStock(order, "Xuất kho bàn giao vận chuyển đơn " + order.getOrderCode());
            }
        } else if (toStatus == OrderStatus.CANCELLED) {
            order.setCancelReason(note);
            order.setReservationExpiresAt(null);
            if (order.getPaymentStatus() == PaymentStatus.PAID) {
                order.setPaymentStatus(PaymentStatus.REFUND_REQUIRED);
            } else {
                order.setPaymentStatus(PaymentStatus.CANCELLED);
            }
            releaseOrderReservation(order, "Quản trị viên hủy đơn " + order.getOrderCode() + ": " + note);
        } else if (toStatus == OrderStatus.RETURNED) {
            restockReturnedOrder(order, "Hoàn hàng giao thất bại về kho cho đơn " + order.getOrderCode(), clientIp);
            if (order.getPaymentStatus() == PaymentStatus.PAID) {
                order.setPaymentStatus(PaymentStatus.REFUND_REQUIRED);
            }
        } else if (toStatus == OrderStatus.DELIVERED || toStatus == OrderStatus.COMPLETED) {
            if (order.getPaymentMethod() == PaymentMethod.COD
                && order.getPaymentStatus() == PaymentStatus.UNPAID) {
                order.setPaymentStatus(PaymentStatus.PAID);
                eventPublisher.publishEvent(new OrderPaidEvent(
                    order.getId(),
                    order.getOrderCode(),
                    order.getUserId(),
                    order.getTotalAmount()
                ));
            }
        }

        order.setStatus(toStatus);
        OrderEntity saved = orderRepository.save(order);

        AuthPrincipal actor = SecurityUtils.requirePrincipal();
        recordHistory(saved.getId(), fromStatus, toStatus, note, actor.userId(), actor.email());
        auditService.record(AuditCommand.success(
            actor.userId(),
            actor.email(),
            "ORDER_STATUS_UPDATED",
            "ORDER",
            saved.getOrderCode(),
            fromStatus + " -> " + toStatus + (StringUtils.hasText(saved.getTrackingCode())
                ? ", tracking=" + saved.getTrackingCode() : "") + ", note=" + note,
            clientIp
        ));

        if (toStatus == OrderStatus.CANCELLED) {
            eventPublisher.publishEvent(new OrderCancelledEvent(
                saved.getId(),
                saved.getOrderCode(),
                saved.getUserId(),
                saved.getPaymentStatus(),
                note
            ));
        }

        return toDetailDto(saved);
    }

    private PageResponse<OrderSummaryDto> toSummaryPage(Page<OrderEntity> page) {
        List<Long> orderIds = page.getContent().stream().map(OrderEntity::getId).toList();
        Map<Long, Integer> itemCounts = orderIds.isEmpty()
            ? Map.of()
            : orderItemRepository.findByOrderIdIn(orderIds).stream()
                .collect(Collectors.groupingBy(
                    OrderItemEntity::getOrderId,
                    Collectors.summingInt(OrderItemEntity::getQuantity)
                ));

        return PageResponse.from(page.map(o -> new OrderSummaryDto(
            o.getId(),
            o.getOrderCode(),
            o.getStatus(),
            o.getPaymentMethod(),
            o.getPaymentStatus(),
            o.getShippingMethod(),
            o.getTotalAmount(),
            itemCounts.getOrDefault(o.getId(), 0),
            o.getReservationExpiresAt(),
            o.getCreatedAt(),
            o.getShippingRecipientName(),
            o.getTrackingCode()
        )));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDetailDto getMyOrder(Long userId, Long orderId) {
        OrderEntity order = findOwnedOrder(userId, orderId);
        return toDetailDto(order);
    }

    @Override
    @Transactional
    public OrderDetailDto cancelMyOrder(Long userId, Long orderId, String reason, String clientIp) {
        OrderEntity order = findOwnedOrder(userId, orderId);
        if (!CANCELLABLE_STATUSES.contains(order.getStatus())) {
            throw new AppException(ErrorCode.ORDER_CANNOT_CANCEL);
        }

        String normalizedReason = StringUtils.hasText(reason) ? reason.trim() : "Khách hàng yêu cầu hủy đơn";
        OrderStatus previousStatus = order.getStatus();
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(normalizedReason);

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUND_REQUIRED);
        } else {
            order.setPaymentStatus(PaymentStatus.CANCELLED);
        }

        OrderEntity saved = orderRepository.save(order);
        releaseOrderReservation(saved, "Hủy đơn hàng " + saved.getOrderCode() + ": " + normalizedReason);

        AuthPrincipal actor = SecurityUtils.currentPrincipal().orElse(null);
        recordHistory(
            saved.getId(),
            previousStatus,
            OrderStatus.CANCELLED,
            normalizedReason,
            userId,
            actor != null ? actor.email() : null
        );

        auditService.record(AuditCommand.success(
            userId,
            actor != null ? actor.email() : null,
            "ORDER_CANCELLED",
            "ORDER",
            saved.getOrderCode(),
            "reason=" + normalizedReason + ", paymentStatus=" + saved.getPaymentStatus(),
            clientIp
        ));

        eventPublisher.publishEvent(new OrderCancelledEvent(
            saved.getId(),
            saved.getOrderCode(),
            saved.getUserId(),
            saved.getPaymentStatus(),
            normalizedReason
        ));

        return toDetailDto(saved);
    }

    @Transactional
    int expireOverdueReservations() {
        List<OrderEntity> expired = orderRepository.findExpiredPendingOrders(
            OrderStatus.PENDING,
            PaymentMethod.VNPAY,
            PaymentStatus.PAID,
            Instant.now()
        );
        for (OrderEntity order : expired) {
            OrderStatus prev = order.getStatus();
            order.setStatus(OrderStatus.CANCELLED);
            order.setPaymentStatus(PaymentStatus.CANCELLED);
            order.setCancelReason("Hết hạn giữ hàng chờ thanh toán VNPay");
            orderRepository.save(order);

            releaseOrderReservation(order, "Giải phóng tồn kho do quá hạn thanh toán " + order.getOrderCode());
            recordHistory(
                order.getId(),
                prev,
                OrderStatus.CANCELLED,
                "Tự động hủy do quá hạn chờ thanh toán",
                null,
                "SYSTEM"
            );
            auditService.record(AuditCommand.success(
                null,
                "SYSTEM",
                "ORDER_RESERVATION_EXPIRED",
                "ORDER",
                order.getOrderCode(),
                "Released inventory reservation after timeout",
                "127.0.0.1"
            ));
            eventPublisher.publishEvent(new OrderCancelledEvent(
                order.getId(),
                order.getOrderCode(),
                order.getUserId(),
                order.getPaymentStatus(),
                "Reservation expired"
            ));
        }
        return expired.size();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrderPaymentView> findForPayment(Long orderId) {
        return orderRepository.findById(orderId).map(o -> new OrderPaymentView(
            o.getId(),
            o.getOrderCode(),
            o.getUserId(),
            o.getStatus(),
            o.getPaymentMethod(),
            o.getPaymentStatus(),
            o.getTotalAmount(),
            o.getReservationExpiresAt()
        ));
    }

    @Override
    @Transactional
    public void markPaymentPending(Long orderId) {
        orderRepository.findById(orderId).ifPresent(order -> {
            if (order.getPaymentStatus() != PaymentStatus.PAID) {
                order.setPaymentStatus(PaymentStatus.PENDING);
                orderRepository.save(order);
            }
        });
    }

    @Override
    @Transactional
    public void markPaymentSucceeded(Long orderId, String txnRef, String clientIp) {
        OrderEntity order = orderRepository.findById(orderId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return;
        }

        order.setPaymentStatus(PaymentStatus.PAID);
        order.setReservationExpiresAt(null);
        OrderEntity saved = orderRepository.save(order);

        recordHistory(
            saved.getId(),
            saved.getStatus(),
            saved.getStatus(),
            "Thanh toán VNPay thành công (mã GD: " + txnRef + ")",
            null,
            "VNPAY_IPN"
        );
        auditService.record(AuditCommand.success(
            saved.getUserId(),
            "VNPAY_IPN",
            "ORDER_PAID",
            "ORDER",
            saved.getOrderCode(),
            "txnRef=" + txnRef + ", amount=" + saved.getTotalAmount(),
            clientIp
        ));
        eventPublisher.publishEvent(new OrderPaidEvent(
            saved.getId(),
            saved.getOrderCode(),
            saved.getUserId(),
            saved.getTotalAmount()
        ));
    }

    @Override
    @Transactional
    public void markPaymentFailed(Long orderId, String reason) {
        orderRepository.findById(orderId).ifPresent(order -> {
            if (order.getPaymentStatus() != PaymentStatus.PAID) {
                order.setPaymentStatus(PaymentStatus.FAILED);
                orderRepository.save(order);
                recordHistory(
                    order.getId(),
                    order.getStatus(),
                    order.getStatus(),
                    "Thanh toán thất bại: " + reason,
                    null,
                    "VNPAY_IPN"
                );
            }
        });
    }

    private void releaseOrderReservation(OrderEntity order, String reason) {
        List<StockReservationLine> lines = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
            .map(i -> new StockReservationLine(i.getVariantId(), i.getQuantity()))
            .toList();
        inventoryService.releaseReservation(lines, "ORDER", order.getOrderCode(), reason);
    }

    private void commitOrderStock(OrderEntity order, String reason) {
        List<StockReservationLine> lines = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
            .map(i -> new StockReservationLine(i.getVariantId(), i.getQuantity()))
            .toList();
        inventoryService.commitReservedStock(lines, "ORDER", order.getOrderCode(), reason);
    }

    private void restockReturnedOrder(OrderEntity order, String reason, String clientIp) {
        List<OrderItemEntity> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId());
        for (OrderItemEntity item : items) {
            inventoryService.adjustStock(
                new AdjustStockRequest(null, item.getVariantId(), MovementType.INBOUND, item.getQuantity(), reason),
                clientIp
            );
        }
    }

    private String defaultTransitionNote(OrderStatus status) {
        return switch (status) {
            case CONFIRMED -> "Đã xác nhận đơn hàng";
            case PROCESSING -> "Đang chuẩn bị và đóng gói sản phẩm";
            case SHIPPED -> "Đã bàn giao đơn vị vận chuyển";
            case DELIVERED -> "Giao hàng thành công";
            case DELIVERY_FAILED -> "Giao hàng không thành công";
            case COMPLETED -> "Đơn hàng hoàn tất";
            case CANCELLED -> "Quản trị viên hủy đơn hàng";
            case RETURNED -> "Hàng đã hoàn về kho";
            default -> "Cập nhật trạng thái đơn hàng";
        };
    }

    private OrderEntity findOwnedOrder(Long userId, Long orderId) {
        OrderEntity order = orderRepository.findById(orderId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn hàng"));
        if (!order.getUserId().equals(userId)) {
            throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền truy cập đơn hàng này");
        }
        return order;
    }

    private BigDecimal calculateShippingFee(ShippingMethod method, BigDecimal subtotal) {
        if (method == ShippingMethod.EXPRESS) {
            return expressShippingFee;
        }
        return subtotal.compareTo(freeShippingThreshold) >= 0 ? BigDecimal.ZERO : standardShippingFee;
    }

    private String resolveIdempotencyKey(String headerKey, String bodyKey) {
        if (StringUtils.hasText(headerKey)) {
            return headerKey.trim();
        }
        if (StringUtils.hasText(bodyKey)) {
            return bodyKey.trim();
        }
        return UUID.randomUUID().toString();
    }

    private String generateOrderCode() {
        String datePart = CODE_DATE.format(Instant.now());
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "NT" + datePart + "-" + suffix;
    }

    private void recordHistory(
        Long orderId,
        OrderStatus fromStatus,
        OrderStatus toStatus,
        String note,
        Long actorUserId,
        String actorEmail
    ) {
        OrderStatusHistoryEntity h = new OrderStatusHistoryEntity();
        h.setOrderId(orderId);
        h.setFromStatus(fromStatus);
        h.setToStatus(toStatus);
        h.setNote(note);
        h.setActorUserId(actorUserId);
        h.setActorEmail(actorEmail);
        historyRepository.save(h);
    }

    private OrderDetailDto toDetailDto(OrderEntity o) {
        List<OrderItemDto> items = orderItemRepository.findByOrderIdOrderByIdAsc(o.getId()).stream()
            .map(i -> new OrderItemDto(
                i.getId(),
                i.getProductId(),
                i.getVariantId(),
                i.getProductName(),
                i.getVariantName(),
                i.getSku(),
                i.getUnitPrice(),
                i.getQuantity(),
                i.getLineTotal()
            ))
            .toList();

        List<OrderStatusHistoryDto> histories = historyRepository.findByOrderIdOrderByCreatedAtAsc(o.getId()).stream()
            .map(h -> new OrderStatusHistoryDto(
                h.getId(),
                h.getFromStatus(),
                h.getToStatus(),
                h.getNote(),
                h.getActorEmail(),
                h.getCreatedAt()
            ))
            .toList();

        return new OrderDetailDto(
            o.getId(),
            o.getOrderCode(),
            o.getUserId(),
            o.getStatus(),
            o.getPaymentMethod(),
            o.getPaymentStatus(),
            o.getShippingMethod(),
            o.getSubtotalAmount(),
            o.getShippingFee(),
            o.getTotalAmount(),
            new ShippingAddressSnapshot(
                o.getShippingRecipientName(),
                o.getShippingPhone(),
                o.getShippingProvince(),
                o.getShippingDistrict(),
                o.getShippingWard(),
                o.getShippingStreetLine()
            ),
            o.getCustomerNote(),
            o.getCancelReason(),
            o.getTrackingCode(),
            o.getCarrierName(),
            o.getReservationExpiresAt(),
            items,
            histories,
            o.getCreatedAt(),
            o.getUpdatedAt()
        );
    }
}
