package com.nhantech.store.cart;

import com.nhantech.store.cart.CartDtos.AddCartItemRequest;
import com.nhantech.store.cart.CartDtos.CartDto;

public interface CartService {

    CartDto getMyCart(Long userId);

    CartDto addItem(Long userId, AddCartItemRequest request);

    CartDto updateItemQuantity(Long userId, Long itemId, int quantity);

    CartDto removeItem(Long userId, Long itemId);

    void clearCart(Long userId);
}
