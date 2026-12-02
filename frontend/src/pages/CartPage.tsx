import { useState } from 'react';
import { AlertTriangle, Package, ShoppingCart, Trash2 } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { useCart } from '../context/CartContext';
import { ApiError } from '../lib/api';

const formatVnd = (amount: number) => new Intl.NumberFormat('vi-VN').format(amount) + ' ₫';

export function CartPage() {
  const navigate = useNavigate();
  const { cart, loading, updateQuantity, removeItem, clearCart } = useCart();
  const [error, setError] = useState<string | null>(null);
  const [busyItemId, setBusyItemId] = useState<number | null>(null);

  const handleQty = async (itemId: number, nextQty: number) => {
    if (nextQty < 1) return;
    setError(null);
    setBusyItemId(itemId);
    try {
      await updateQuantity(itemId, nextQty);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Không thể cập nhật số lượng');
    } finally {
      setBusyItemId(null);
    }
  };

  const handleRemove = async (itemId: number) => {
    setError(null);
    setBusyItemId(itemId);
    try {
      await removeItem(itemId);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Không thể xóa sản phẩm');
    } finally {
      setBusyItemId(null);
    }
  };

  if (loading && !cart) {
    return (
      <div className="max-w-6xl mx-auto px-4 py-16 text-center text-sm text-slate-500">
        Đang tải giỏ hàng...
      </div>
    );
  }

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-slate-900">Giỏ hàng của bạn</h1>
        {cart && cart.items.length > 0 && (
          <button
            onClick={() => void clearCart()}
            className="text-xs text-rose-600 hover:underline font-medium"
          >
            Xóa toàn bộ giỏ
          </button>
        )}
      </div>

      {error && (
        <div className="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
          {error}
        </div>
      )}

      {!cart || cart.items.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center space-y-4">
          <ShoppingCart className="h-12 w-12 text-slate-300 mx-auto" />
          <div className="text-slate-700 font-medium">Giỏ hàng đang trống</div>
          <Link
            to="/san-pham"
            className="inline-block px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
          >
            Khám phá sản phẩm ngay
          </Link>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <div className="lg:col-span-8 space-y-3">
            {cart.items.map((item) => (
              <div
                key={item.id}
                className={`bg-white rounded-2xl border p-4 flex flex-col sm:flex-row items-start sm:items-center gap-4 shadow-sm ${
                  item.purchasable ? 'border-slate-200' : 'border-amber-300 bg-amber-50/30'
                }`}
              >
                <div className="h-20 w-20 rounded-xl bg-slate-100 border border-slate-200 overflow-hidden flex items-center justify-center shrink-0">
                  {item.primaryImageUrl ? (
                    <img src={item.primaryImageUrl} alt={item.productName} className="h-full w-full object-cover" />
                  ) : (
                    <Package className="h-8 w-8 text-slate-300" />
                  )}
                </div>

                <div className="flex-1 min-w-0">
                  <Link
                    to={item.productSlug ? `/san-pham/${item.productSlug}` : '/san-pham'}
                    className="font-semibold text-slate-900 hover:text-brand-600 line-clamp-1"
                  >
                    {item.productName}
                  </Link>
                  <div className="text-xs text-slate-500 mt-0.5">
                    {item.variantName} • SKU: <span className="font-mono">{item.sku}</span>
                  </div>
                  <div className="text-sm font-bold text-rose-600 mt-1">{formatVnd(item.unitPrice)}</div>
                  {!item.purchasable && item.unavailableReason && (
                    <div className="mt-1.5 inline-flex items-center gap-1.5 text-xs text-amber-800 bg-amber-100 px-2.5 py-1 rounded-lg">
                      <AlertTriangle className="h-3.5 w-3.5 shrink-0" />
                      {item.unavailableReason}
                    </div>
                  )}
                </div>

                <div className="flex items-center gap-3 self-end sm:self-center">
                  <div className="flex items-center border border-slate-300 rounded-xl overflow-hidden bg-white">
                    <button
                      type="button"
                      disabled={busyItemId === item.id || item.quantity <= 1}
                      onClick={() => void handleQty(item.id, item.quantity - 1)}
                      className="px-3 py-1.5 text-sm hover:bg-slate-100 disabled:opacity-40"
                    >
                      −
                    </button>
                    <span className="px-3 py-1.5 text-sm font-semibold">{item.quantity}</span>
                    <button
                      type="button"
                      disabled={busyItemId === item.id || !item.purchasable || item.quantity >= item.availableQuantity}
                      onClick={() => void handleQty(item.id, item.quantity + 1)}
                      className="px-3 py-1.5 text-sm hover:bg-slate-100 disabled:opacity-40"
                    >
                      +
                    </button>
                  </div>

                  <div className="text-right min-w-[105px]">
                    <div className="text-sm font-bold text-slate-900">{formatVnd(item.lineTotal)}</div>
                  </div>

                  <button
                    type="button"
                    disabled={busyItemId === item.id}
                    onClick={() => void handleRemove(item.id)}
                    className="p-2 text-slate-400 hover:text-rose-600"
                    title="Xóa khỏi giỏ"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>

          <div className="lg:col-span-4 bg-white rounded-2xl border border-slate-200 p-6 shadow-sm h-fit space-y-4">
            <h2 className="text-lg font-bold text-slate-900">Tóm tắt giỏ hàng</h2>
            <div className="space-y-2 text-sm border-b border-slate-100 pb-4">
              <div className="flex justify-between text-slate-600">
                <span>Tổng số lượng</span>
                <span className="font-medium text-slate-900">{cart.totalQuantity} sản phẩm</span>
              </div>
              <div className="flex justify-between text-slate-600">
                <span>Tạm tính</span>
                <span className="text-lg font-bold text-rose-600">{formatVnd(cart.estimatedSubtotal)}</span>
              </div>
            </div>

            <p className="text-xs text-slate-500 leading-relaxed bg-slate-50 p-3 rounded-xl">
              {cart.pricingNote}
            </p>

            <button
              type="button"
              disabled={cart.hasUnavailableItems}
              onClick={() => navigate('/checkout')}
              className="w-full py-3 rounded-xl bg-brand-600 text-white font-semibold text-sm hover:bg-brand-700 disabled:bg-slate-200 disabled:text-slate-500 disabled:cursor-not-allowed transition-colors"
            >
              {cart.hasUnavailableItems
                ? 'Vui lòng bỏ sản phẩm không khả dụng để checkout'
                : 'Tiến hành Checkout'}
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
