package com.nhantech.store.cart.internal;

import com.nhantech.store.cart.CartDtos.AddCartItemRequest;
import com.nhantech.store.cart.CartDtos.CartDto;
import com.nhantech.store.cart.CartDtos.CartItemDto;
import com.nhantech.store.cart.CartService;
import com.nhantech.store.catalog.CatalogDtos.VariantLookupDto;
import com.nhantech.store.catalog.CatalogQueryService;
import com.nhantech.store.catalog.ProductStatus;
import com.nhantech.store.catalog.VariantStatus;
import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.inventory.InventoryService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CartServiceImpl implements CartService {

    private static final String PRICING_NOTE =
        "Giá trong giỏ chỉ là tạm tính; hệ thống sẽ kiểm tra lại giá, khuyến mãi và tồn kho khi checkout.";

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final CatalogQueryService catalogQueryService;
    private final InventoryService inventoryService;

    CartServiceImpl(
        CartRepository cartRepository,
        CartItemRepository cartItemRepository,
        CatalogQueryService catalogQueryService,
        InventoryService inventoryService
    ) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.catalogQueryService = catalogQueryService;
        this.inventoryService = inventoryService;
    }

    @Override
    @Transactional
    public CartDto getMyCart(Long userId) {
        CartEntity cart = getOrCreateCart(userId);
        return buildCartDto(cart);
    }

    @Override
    @Transactional
    public CartDto addItem(Long userId, AddCartItemRequest request) {
        VariantLookupDto variant = requirePurchasableVariant(request.variantId());
        CartEntity cart = getOrCreateCart(userId);

        CartItemEntity item = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variant.variantId())
            .orElseGet(() -> {
                CartItemEntity created = new CartItemEntity();
                created.setCart(cart);
                created.setVariantId(variant.variantId());
                created.setQuantity(0);
                return created;
            });

        int desiredQty = item.getQuantity() + request.quantity();
        ensureSufficientStock(variant.variantId(), desiredQty);

        item.setQuantity(desiredQty);
        cartItemRepository.save(item);
        return buildCartDto(cart);
    }

    @Override
    @Transactional
    public CartDto updateItemQuantity(Long userId, Long itemId, int quantity) {
        CartItemEntity item = findOwnedItem(userId, itemId);
        requirePurchasableVariant(item.getVariantId());
        ensureSufficientStock(item.getVariantId(), quantity);

        item.setQuantity(quantity);
        cartItemRepository.save(item);
        return buildCartDto(item.getCart());
    }

    @Override
    @Transactional
    public CartDto removeItem(Long userId, Long itemId) {
        CartItemEntity item = findOwnedItem(userId, itemId);
        CartEntity cart = item.getCart();
        cartItemRepository.delete(item);
        return buildCartDto(cart);
    }

    @Override
    @Transactional
    public void clearCart(Long userId) {
        cartRepository.findByUserId(userId)
            .ifPresent(cart -> cartItemRepository.deleteByCartId(cart.getId()));
    }

    private CartEntity getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            CartEntity created = new CartEntity();
            created.setUserId(userId);
            return cartRepository.save(created);
        });
    }

    private CartItemEntity findOwnedItem(Long userId, Long itemId) {
        CartItemEntity item = cartItemRepository.findById(itemId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy sản phẩm trong giỏ hàng"));
        if (!item.getCart().getUserId().equals(userId)) {
            throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền thao tác giỏ hàng này");
        }
        return item;
    }

    private VariantLookupDto requirePurchasableVariant(Long variantId) {
        VariantLookupDto variant = catalogQueryService.findVariantById(variantId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy biến thể sản phẩm"));

        if (variant.productStatus() != ProductStatus.PUBLISHED
            || variant.variantStatus() != VariantStatus.ACTIVE) {
            throw new AppException(ErrorCode.PRODUCT_NOT_AVAILABLE);
        }
        return variant;
    }

    private void ensureSufficientStock(Long variantId, int desiredQuantity) {
        int available = inventoryService.getAvailableQuantities(List.of(variantId))
            .getOrDefault(variantId, 0);
        if (desiredQuantity > available) {
            throw new AppException(
                ErrorCode.INSUFFICIENT_STOCK,
                "Kho chỉ còn " + Math.max(0, available) + " sản phẩm có thể bán"
            );
        }
    }

    private CartDto buildCartDto(CartEntity cart) {
        List<CartItemEntity> rawItems = cartItemRepository.findByCartIdOrderByIdAsc(cart.getId());
        if (rawItems.isEmpty()) {
            return new CartDto(cart.getId(), List.of(), 0, BigDecimal.ZERO, false, PRICING_NOTE);
        }

        List<Long> variantIds = rawItems.stream().map(CartItemEntity::getVariantId).toList();
        Map<Long, VariantLookupDto> variants = catalogQueryService.findVariantsByIds(variantIds);
        Map<Long, Integer> stockMap = inventoryService.getAvailableQuantities(variantIds);

        List<CartItemDto> items = rawItems.stream().map(ci -> {
            VariantLookupDto v = variants.get(ci.getVariantId());
            int available = Math.max(0, stockMap.getOrDefault(ci.getVariantId(), 0));

            String unavailableReason = null;
            boolean purchasable = true;
            if (v == null || v.productStatus() != ProductStatus.PUBLISHED || v.variantStatus() != VariantStatus.ACTIVE) {
                purchasable = false;
                unavailableReason = "Sản phẩm hoặc biến thể đã ngừng bán";
            } else if (available <= 0) {
                purchasable = false;
                unavailableReason = "Sản phẩm tạm hết hàng";
            } else if (ci.getQuantity() > available) {
                purchasable = false;
                unavailableReason = "Số lượng vượt quá tồn kho hiện có (" + available + ")";
            }

            BigDecimal unitPrice = v != null ? v.price() : BigDecimal.ZERO;
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(ci.getQuantity()));

            return new CartItemDto(
                ci.getId(),
                ci.getVariantId(),
                v != null ? v.productId() : null,
                v != null ? v.productName() : "Sản phẩm không tồn tại",
                v != null ? v.productSlug() : "",
                v != null ? v.variantName() : "",
                v != null ? v.sku() : "",
                v != null ? v.primaryImageUrl() : null,
                unitPrice,
                ci.getQuantity(),
                lineTotal,
                available,
                purchasable,
                unavailableReason
            );
        }).toList();

        int totalQty = items.stream().mapToInt(CartItemDto::quantity).sum();
        BigDecimal subtotal = items.stream()
            .filter(CartItemDto::purchasable)
            .map(CartItemDto::lineTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean hasUnavailable = items.stream().anyMatch(i -> !i.purchasable());

        return new CartDto(cart.getId(), items, totalQty, subtotal, hasUnavailable, PRICING_NOTE);
    }
}
