import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { CreditCard, Crosshair, ExternalLink, MapPin, ShieldCheck, Truck } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { AddressFormPanel } from '../components/AddressFormPanel';
import { useCart } from '../context/CartContext';
import { ApiError, apiRequest } from '../lib/api';
import type {
  OrderDetailDto,
  PaymentMethod,
  ShippingMethod,
  VnpayPaymentCreatedResponse,
} from '../types/order';
import type { AddressDto, SaveAddressPayload } from '../types/storefront';

const formatVnd = (amount: number) => new Intl.NumberFormat('vi-VN').format(amount) + ' ₫';

export function CheckoutPage() {
  const navigate = useNavigate();
  const { cart, refreshCart } = useCart();

  const [addresses, setAddresses] = useState<AddressDto[]>([]);
  const [selectedAddressId, setSelectedAddressId] = useState<number | null>(null);
  const [shippingMethod, setShippingMethod] = useState<ShippingMethod>('STANDARD');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('COD');
  const [customerNote, setCustomerNote] = useState('');
  const [idempotencyKey] = useState(() => crypto.randomUUID());

  const [showQuickAddr, setShowQuickAddr] = useState(false);

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [vnpaySession, setVnpaySession] = useState<VnpayPaymentCreatedResponse | null>(null);

  const loadAddresses = useCallback(async () => {
    const res = await apiRequest<AddressDto[]>('/api/v1/users/me/addresses');
    setAddresses(res.data);
    if (res.data.length > 0 && !selectedAddressId) {
      const def = res.data.find((a) => a.defaultAddress) ?? res.data[0];
      setSelectedAddressId(def.id);
    }
  }, [selectedAddressId]);

  useEffect(() => {
    void loadAddresses().catch(() => {});
  }, [loadAddresses]);

  const estimatedShippingFee = useMemo(() => {
    if (!cart) return 0;
    if (shippingMethod === 'EXPRESS') return 50000;
    return cart.estimatedSubtotal >= 2000000 ? 0 : 30000;
  }, [cart, shippingMethod]);

  const estimatedTotal = (cart?.estimatedSubtotal ?? 0) + estimatedShippingFee;

  const handleQuickCreateAddress = async (payload: SaveAddressPayload) => {
    setError(null);
    try {
      const res = await apiRequest<AddressDto>('/api/v1/users/me/addresses', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
      setSelectedAddressId(res.data.id);
      setShowQuickAddr(false);
      await loadAddresses();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Không thể lưu địa chỉ');
    }
  };

  const handlePlaceOrder = async (e: FormEvent) => {
    e.preventDefault();
    if (!selectedAddressId) {
      setError('Vui lòng chọn hoặc thêm địa chỉ giao hàng');
      return;
    }
    setError(null);
    setSubmitting(true);

    try {
      const orderRes = await apiRequest<OrderDetailDto>('/api/v1/orders', {
        method: 'POST',
        headers: { 'Idempotency-Key': idempotencyKey },
        body: JSON.stringify({
          addressId: selectedAddressId,
          shippingMethod,
          paymentMethod,
          customerNote: customerNote.trim() || null,
          idempotencyKey,
        }),
      });
      await refreshCart();

      if (paymentMethod === 'COD') {
        navigate(`/don-hang/${orderRes.data.id}`, { replace: true });
        return;
      }

      const payRes = await apiRequest<VnpayPaymentCreatedResponse>('/api/v1/payments/vnpay/create', {
        method: 'POST',
        body: JSON.stringify({ orderId: orderRes.data.id }),
      });
      setVnpaySession(payRes.data);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Không thể đặt hàng, vui lòng thử lại');
    } finally {
      setSubmitting(false);
    }
  };

  const handleSimulateIpn = async (success: boolean) => {
    if (!vnpaySession) return;
    try {
      await apiRequest('/api/v1/payments/vnpay/simulate-ipn', {
        method: 'POST',
        body: JSON.stringify({ vnpTxnRef: vnpaySession.vnpTxnRef, success }),
      });
      navigate(`/don-hang/${vnpaySession.orderId}`, { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Lỗi mô phỏng IPN');
    }
  };

  if (vnpaySession) {
    return (
      <div className="max-w-xl mx-auto my-12 px-4">
        <div className="bg-white rounded-3xl border border-slate-200 p-8 shadow-sm space-y-5">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-blue-50 text-brand-700 text-xs font-semibold">
            <CreditCard className="h-4 w-4" />
            Đã giữ hàng & Tạo giao dịch VNPay
          </div>
          <h1 className="text-2xl font-bold text-slate-900">Đơn #{vnpaySession.orderCode}</h1>
          <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 text-sm space-y-1.5">
            <div>Mã giao dịch VNPay: <strong className="font-mono">{vnpaySession.vnpTxnRef}</strong></div>
            <div>Số tiền thanh toán: <strong className="text-rose-600">{formatVnd(vnpaySession.amount)}</strong></div>
            <div className="text-xs text-slate-500">
              Hệ thống đang giữ tồn kho trong 15 phút để chờ VNPay IPN xác nhận giao dịch.
            </div>
          </div>

          {error && (
            <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
              {error}
            </div>
          )}

          <div className="space-y-3">
            <a
              href={vnpaySession.paymentUrl}
              className="w-full inline-flex items-center justify-center gap-2 py-3 rounded-xl bg-brand-600 text-white font-semibold text-sm hover:bg-brand-700"
            >
              Chuyển tới cổng thanh toán VNPay Sandbox
              <ExternalLink className="h-4 w-4" />
            </a>

            {vnpaySession.devSimulatorEnabled && (
              <div className="p-4 rounded-2xl border border-dashed border-amber-300 bg-amber-50/50 space-y-2">
                <div className="text-xs font-semibold text-amber-800">
                  Chế độ Dev/Sandbox Local (gọi IPN có chữ ký HMAC-SHA512 thật):
                </div>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => void handleSimulateIpn(true)}
                    className="py-2 rounded-xl bg-emerald-600 text-white text-xs font-semibold hover:bg-emerald-700"
                  >
                    Mô phỏng IPN Thành công
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleSimulateIpn(false)}
                    className="py-2 rounded-xl bg-rose-600 text-white text-xs font-semibold hover:bg-rose-700"
                  >
                    Mô phỏng IPN Thất bại
                  </button>
                </div>
              </div>
            )}

            <Link
              to={`/don-hang/${vnpaySession.orderId}`}
              className="block text-center text-sm text-slate-600 hover:underline pt-1"
            >
              Xem chi tiết đơn hàng →
            </Link>
          </div>
        </div>
      </div>
    );
  }

  if (!cart || cart.items.length === 0) {
    return (
      <div className="max-w-lg mx-auto my-14 bg-white rounded-2xl border border-slate-200 p-8 text-center space-y-4">
        <h2 className="text-lg font-bold text-slate-900">Giỏ hàng đang trống</h2>
        <Link to="/san-pham" className="inline-block px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold">
          Chọn sản phẩm
        </Link>
      </div>
    );
  }

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <h1 className="text-2xl font-bold text-slate-900">Checkout & Đặt hàng</h1>

      {error && (
        <div className="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
          {error}
        </div>
      )}

      <form onSubmit={handlePlaceOrder} className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-8 space-y-6">
          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2 font-semibold text-slate-900">
                <MapPin className="h-5 w-5 text-brand-600" />
                Địa chỉ giao hàng
              </div>
              <button
                type="button"
                onClick={() => setShowQuickAddr((v) => !v)}
                className="text-xs font-medium text-brand-600 hover:underline"
              >
                {showQuickAddr ? 'Đóng form' : '+ Thêm địa chỉ mới'}
              </button>
            </div>

            {showQuickAddr && (
              <AddressFormPanel
                defaultChecked
                submitLabel="Lưu địa chỉ giao hàng"
                onSubmit={handleQuickCreateAddress}
                onCancel={() => setShowQuickAddr(false)}
              />
            )}

            {addresses.length === 0 ? (
              <p className="text-sm text-amber-700">
                Bạn chưa có địa chỉ giao hàng. Vui lòng bấm "+ Thêm địa chỉ mới" ở trên.
              </p>
            ) : (
              <div className="space-y-2.5">
                {addresses.map((addr) => (
                  <label
                    key={addr.id}
                    className={`flex items-start gap-3 p-3.5 rounded-xl border cursor-pointer ${
                      selectedAddressId === addr.id
                        ? 'border-brand-600 bg-brand-50/40'
                        : 'border-slate-200 hover:border-slate-300'
                    }`}
                  >
                    <input
                      type="radio"
                      name="addressId"
                      checked={selectedAddressId === addr.id}
                      onChange={() => setSelectedAddressId(addr.id)}
                      className="mt-1"
                    />
                    <div className="text-sm">
                      <div className="font-semibold text-slate-900 flex flex-wrap items-center gap-2">
                        <span>{addr.recipientName} • {addr.phone}</span>
                        {addr.defaultAddress && (
                          <span className="text-[11px] px-2 py-0.5 rounded-full bg-emerald-50 text-emerald-700">
                            Mặc định
                          </span>
                        )}
                        {addr.locationSource === 'GPS' && (
                          <span className="inline-flex items-center gap-1 text-[11px] px-2 py-0.5 rounded-full bg-blue-50 text-brand-700">
                            <Crosshair className="h-3 w-3" />
                            Vị trí GPS
                          </span>
                        )}
                      </div>
                      <div className="text-xs text-slate-600 mt-0.5">
                        {[addr.streetLine, addr.ward, addr.district, addr.province].filter(Boolean).join(', ')}
                      </div>
                    </div>
                  </label>
                ))}
              </div>
            )}
          </div>

          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
            <div className="flex items-center gap-2 font-semibold text-slate-900">
              <Truck className="h-5 w-5 text-brand-600" />
              Phương thức giao hàng
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <label className={`p-3.5 rounded-xl border cursor-pointer ${shippingMethod === 'STANDARD' ? 'border-brand-600 bg-brand-50/40' : 'border-slate-200'}`}>
                <div className="flex items-center gap-2 font-semibold text-sm">
                  <input type="radio" checked={shippingMethod === 'STANDARD'} onChange={() => setShippingMethod('STANDARD')} />
                  Giao hàng tiêu chuẩn
                </div>
                <div className="text-xs text-slate-500 mt-1">30.000 ₫ (Miễn phí cho đơn từ 2.000.000 ₫)</div>
              </label>
              <label className={`p-3.5 rounded-xl border cursor-pointer ${shippingMethod === 'EXPRESS' ? 'border-brand-600 bg-brand-50/40' : 'border-slate-200'}`}>
                <div className="flex items-center gap-2 font-semibold text-sm">
                  <input type="radio" checked={shippingMethod === 'EXPRESS'} onChange={() => setShippingMethod('EXPRESS')} />
                  Giao hàng hỏa tốc
                </div>
                <div className="text-xs text-slate-500 mt-1">50.000 ₫ (Ưu tiên xử lý nhanh)</div>
              </label>
            </div>
          </div>

          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
            <div className="flex items-center gap-2 font-semibold text-slate-900">
              <CreditCard className="h-5 w-5 text-brand-600" />
              Phương thức thanh toán
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <label className={`p-3.5 rounded-xl border cursor-pointer ${paymentMethod === 'COD' ? 'border-brand-600 bg-brand-50/40' : 'border-slate-200'}`}>
                <div className="flex items-center gap-2 font-semibold text-sm">
                  <input type="radio" checked={paymentMethod === 'COD'} onChange={() => setPaymentMethod('COD')} />
                  Thanh toán khi nhận hàng (COD)
                </div>
                <div className="text-xs text-slate-500 mt-1">Thanh toán tiền mặt cho shipper khi nhận máy.</div>
              </label>
              <label className={`p-3.5 rounded-xl border cursor-pointer ${paymentMethod === 'VNPAY' ? 'border-brand-600 bg-brand-50/40' : 'border-slate-200'}`}>
                <div className="flex items-center gap-2 font-semibold text-sm">
                  <input type="radio" checked={paymentMethod === 'VNPAY'} onChange={() => setPaymentMethod('VNPAY')} />
                  VNPay Sandbox (Online)
                </div>
                <div className="text-xs text-slate-500 mt-1">Giữ hàng 15 phút và xác nhận qua VNPay IPN.</div>
              </label>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Ghi chú đơn hàng (không bắt buộc)</label>
              <input
                type="text"
                value={customerNote}
                onChange={(e) => setCustomerNote(e.target.value)}
                placeholder="Ví dụ: Giao giờ hành chính..."
                className="w-full px-3.5 py-2 rounded-xl border border-slate-300 text-sm"
              />
            </div>
          </div>
        </div>

        <div className="lg:col-span-4 bg-white rounded-2xl border border-slate-200 p-6 shadow-sm h-fit space-y-4">
          <h2 className="text-lg font-bold text-slate-900">Đơn hàng của bạn</h2>
          <div className="divide-y divide-slate-100 max-h-64 overflow-auto">
            {cart.items.map((item) => (
              <div key={item.id} className="py-2.5 flex justify-between gap-2 text-sm">
                <div className="min-w-0">
                  <div className="font-medium text-slate-900 truncate">{item.productName}</div>
                  <div className="text-xs text-slate-500">
                    {item.variantName} x {item.quantity}
                  </div>
                </div>
                <div className="font-semibold text-slate-900 shrink-0">{formatVnd(item.lineTotal)}</div>
              </div>
            ))}
          </div>

          <div className="space-y-2 text-sm border-t border-slate-100 pt-4">
            <div className="flex justify-between text-slate-600">
              <span>Tạm tính</span>
              <span>{formatVnd(cart.estimatedSubtotal)}</span>
            </div>
            <div className="flex justify-between text-slate-600">
              <span>Phí giao hàng</span>
              <span>{estimatedShippingFee === 0 ? 'Miễn phí' : formatVnd(estimatedShippingFee)}</span>
            </div>
            <div className="flex justify-between font-bold text-base text-slate-900 pt-2 border-t border-slate-100">
              <span>Tổng thanh toán</span>
              <span className="text-rose-600">{formatVnd(estimatedTotal)}</span>
            </div>
          </div>

          <div className="flex items-start gap-2 text-xs text-slate-500 bg-slate-50 p-3 rounded-xl">
            <ShieldCheck className="h-4 w-4 text-emerald-600 shrink-0 mt-0.5" />
            <span>Giá, phí vận chuyển và tồn kho được backend kiểm tra & tính lại chính xác khi tạo đơn.</span>
          </div>

          <button
            type="submit"
            disabled={submitting || !selectedAddressId}
            className="w-full py-3 rounded-xl bg-brand-600 text-white font-semibold text-sm hover:bg-brand-700 disabled:opacity-50"
          >
            {submitting ? 'Đang xử lý đơn hàng...' : 'Xác nhận đặt hàng'}
          </button>
        </div>
      </form>
    </div>
  );
}
