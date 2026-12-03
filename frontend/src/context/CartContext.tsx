import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { useAuth } from './AuthContext';
import { apiRequest } from '../lib/api';
import type { CartDto } from '../types/storefront';

interface CartContextValue {
  cart: CartDto | null;
  loading: boolean;
  refreshCart: () => Promise<void>;
  addToCart: (variantId: number, quantity: number) => Promise<CartDto>;
  updateQuantity: (itemId: number, quantity: number) => Promise<CartDto>;
  removeItem: (itemId: number) => Promise<CartDto>;
  clearCart: () => Promise<void>;
}

const CartContext = createContext<CartContextValue | null>(null);

export function CartProvider({ children }: { children: ReactNode }) {
  const { user, isAuthenticated } = useAuth();
  const isAdminAccount = user?.roles.includes('ADMIN') ?? false;
  const [cart, setCart] = useState<CartDto | null>(null);
  const [loading, setLoading] = useState(false);

  const refreshCart = useCallback(async () => {
    if (!isAuthenticated || isAdminAccount) {
      setCart(null);
      return;
    }
    setLoading(true);
    try {
      const res = await apiRequest<CartDto>('/api/v1/cart');
      setCart(res.data);
    } catch {
      setCart(null);
    } finally {
      setLoading(false);
    }
  }, [isAuthenticated, isAdminAccount]);

  useEffect(() => {
    void refreshCart();
  }, [refreshCart]);

  const addToCart = useCallback(async (variantId: number, quantity: number) => {
    const res = await apiRequest<CartDto>('/api/v1/cart/items', {
      method: 'POST',
      body: JSON.stringify({ variantId, quantity }),
    });
    setCart(res.data);
    return res.data;
  }, []);

  const updateQuantity = useCallback(async (itemId: number, quantity: number) => {
    const res = await apiRequest<CartDto>(`/api/v1/cart/items/${itemId}`, {
      method: 'PUT',
      body: JSON.stringify({ quantity }),
    });
    setCart(res.data);
    return res.data;
  }, []);

  const removeItem = useCallback(async (itemId: number) => {
    const res = await apiRequest<CartDto>(`/api/v1/cart/items/${itemId}`, {
      method: 'DELETE',
    });
    setCart(res.data);
    return res.data;
  }, []);

  const clearCart = useCallback(async () => {
    await apiRequest<void>('/api/v1/cart', { method: 'DELETE' });
    await refreshCart();
  }, [refreshCart]);

  return (
    <CartContext.Provider
      value={{ cart, loading, refreshCart, addToCart, updateQuantity, removeItem, clearCart }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart phải được dùng trong CartProvider');
  return ctx;
}
