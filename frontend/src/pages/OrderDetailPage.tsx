import { useCallback, useEffect, useState } from 'react';
import { ArrowLeft, CreditCard, ExternalLink, Truck, XCircle } from 'lucide-react';
import { Link, useParams } from 'react-router-dom';
import { ApiError, apiRequest } from '../lib/api';
import type { OrderDetailDto, VnpayPaymentCreatedResponse } from '../types/order';

const formatVnd = (amount: number) => new Intl.NumberFormat('vi-VN').format(amount) + ' ₫';

export function OrderDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [order, setOrder] = useState<OrderDetailDto | null>(null);
  const [vnpaySession, setVnpaySession] = useState<VnpayPaymentCreatedResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  const loadOrder = useCallback(async () => {
    if (!id) return;
    setLoading(true);
    setError(null);
    try {
      const res = await apiRequest<OrderDetailDto>(`/api/v1/orders/${id}`);
      setOrder(res.data);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Không tải được chi tiết đơn hàng');
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    void loadOrder();
  }, [loadOrder]);

  const handleCancelOrder = async () => {
    if (!order) return;
    const reason = window.prompt('Nhập lý do hủy đơn hàng:', 'Thay đổi nhu cầu mua');
    if (reason === null) return;
    setError(null);
    try {
      const res = await apiRequest<OrderDetailDto>(`/api/v1/orders/${order.id}/cancel`, {
        method: 'POST',
        body: JSON.stringify({ reason }),
      });
      setOrder(res.data);
      setVnpaySession(null);
      setMessage('Đơn hàng đã được hủy và hoàn trả giữ tồn kho.');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Không thể hủy đơn hàng');
    }
  };

  const handleInitVnpay = async () => {
    if (!order) return;
    setError(null);
    try {
      const res = await apiRequest<VnpayPaymentCreatedResponse>('/api/v1/payments/vnpay/create', {
        method: 'POST',
        body: JSON.stringify({ orderId: order.id }),
      });
      setVnpaySession(res.data);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Không thể tạo thanh toán VNPay');
    }
  };

  const handleSimulateIpn = async (success: boolean) => {
    if (!vnpaySession) return;
    try {
      await apiRequest('/api/v1/payments/vnpay/simulate-ipn', {
        method: 'POST',
        body: JSON.stringify({ vnpTxnRef: vnpaySession.vnpTxnRef, success }),
      });
      setVnpaySession(null);
      setMessage(success ? 'VNPay IPN xác nhận thanh toán thành công.' : 'VNPay IPN báo thanh toán thất bại.');
      await loadOrder();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Lỗi mô phỏng IPN');
    }
  };

  if (loading) {
    return (
      <div className="max-w-5xl mx-auto px-4 py-16 text-center text-sm text-slate-500">
        Đang tải chi tiết đơn hàng...
      </div>
    );
  }

  if (!order) {
    return (
      <div className="max-w-lg mx-auto my-14 bg-white rounded-2xl border border-slate-200 p-8 text-center space-y-4">
        <div className="text-rose-600 font-semibold">{error ?? 'Không tìm thấy đơn hàng'}</div>
        <Link to="/don-hang" className="inline-block px-4 py-2 rounded-xl bg-brand-600 text-white text-sm">
          Quay lại danh sách đơn hàng
        </Link>
      </div>
    );
  }

  const canCancel = ['PENDING', 'CONFIRMED', 'PROCESSING'].includes(order.status);
  const canPayVnpay = order.status === 'PENDING' && order.paymentMethod === 'VNPAY' && order.paymentStatus !== 'PAID';

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <Link to="/don-hang" className="inline-flex items-center gap-1.5 text-sm text-slate-600 hover:text-brand-600">
        <ArrowLeft className="h-4 w-4" />
        Đơn hàng của tôi
      </Link>

      {error && (
        <div className="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
          {error}
        </div>
      )}
      {message && (
        <div className="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-700 text-sm">
          {message}
        </div>
      )}

      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-4">
          <div>
            <h1 className="text-xl font-bold text-slate-900">Đơn hàng #{order.orderCode}</h1>
            <p className="text-xs text-slate-500 mt-0.5">
              Đặt lúc {new Date(order.createdAt).toLocaleString('vi-VN')} • Giao: {order.shippingMethod}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <span className="px-3 py-1 rounded-full text-xs font-semibold bg-slate-100 text-slate-800">
              Trạng thái đơn: {order.status}
            </span>
            <span
              className={`px-3 py-1 rounded-full text-xs font-semibold ${
                order.paymentStatus === 'PAID'
                  ? 'bg-emerald-50 text-emerald-700'
                  : order.paymentStatus === 'FAILED' || order.paymentStatus === 'REFUND_REQUIRED'
                  ? 'bg-rose-50 text-rose-700'
                  : 'bg-amber-50 text-amber-700'
              }`}
            >
              Thanh toán ({order.paymentMethod}): {order.paymentStatus}
            </span>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-sm">
          <div className="p-4 rounded-xl bg-slate-50 space-y-1">
            <div className="font-semibold text-slate-900">Địa chỉ nhận hàng (Snapshot)</div>
            <div>{order.shippingAddress.recipientName} • {order.shippingAddress.phone}</div>
            <div className="text-slate-600 text-xs">
              {[
                order.shippingAddress.streetLine,
                order.shippingAddress.ward,
                order.shippingAddress.district,
                order.shippingAddress.province,
              ]
                .filter(Boolean)
                .join(', ')}
            </div>
            {order.trackingCode ? (
              <div className="mt-2 inline-flex items-center gap-1.5 px-3 py-1 rounded-lg bg-indigo-50 border border-indigo-200 text-xs text-indigo-800 font-semibold">
                <Truck className="h-3.5 w-3.5" />
                Mã vận đơn: <span className="font-mono">{order.trackingCode}</span>
                {order.carrierName ? ` • ${order.carrierName}` : ''}
              </div>
            ) : (
              <div className="mt-2 text-xs text-slate-500">
                Mã vận đơn: chưa bàn giao đơn vị vận chuyển
              </div>
            )}
          </div>

          <div className="p-4 rounded-xl bg-slate-50 space-y-1">
            <div className="font-semibold text-slate-900">Thanh toán</div>
            <div className="flex justify-between">
              <span className="text-slate-600">Tạm tính:</span>
              <span>{formatVnd(order.subtotalAmount)}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-600">Phí vận chuyển:</span>
              <span>{order.shippingFee === 0 ? 'Miễn phí' : formatVnd(order.shippingFee)}</span>
            </div>
            <div className="flex justify-between font-bold text-base pt-1 border-t border-slate-200">
              <span>Tổng cộng:</span>
              <span className="text-rose-600">{formatVnd(order.totalAmount)}</span>
            </div>
          </div>
        </div>

        <div className="flex flex-wrap gap-3">
          {canPayVnpay && !vnpaySession && (
            <button
              type="button"
              onClick={() => void handleInitVnpay()}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
            >
              <CreditCard className="h-4 w-4" />
              Thanh toán qua VNPay
            </button>
          )}
          {canCancel && (
            <button
              type="button"
              onClick={() => void handleCancelOrder()}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-xl border border-rose-200 text-rose-600 text-sm font-semibold hover:bg-rose-50"
            >
              <XCircle className="h-4 w-4" />
              Hủy đơn hàng
            </button>
          )}
        </div>

        {vnpaySession && (
          <div className="p-4 rounded-xl border border-blue-200 bg-blue-50/40 space-y-3">
            <div className="text-sm font-semibold text-slate-900">
              Giao dịch VNPay #{vnpaySession.vnpTxnRef}
            </div>
            <div className="flex flex-wrap gap-2">
              <a
                href={vnpaySession.paymentUrl}
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-brand-600 text-white text-xs font-semibold"
              >
                Mở cổng VNPay Sandbox
                <ExternalLink className="h-3.5 w-3.5" />
              </a>
              {vnpaySession.devSimulatorEnabled && (
                <>
                  <button
                    type="button"
                    onClick={() => void handleSimulateIpn(true)}
                    className="px-3 py-2 rounded-xl bg-emerald-600 text-white text-xs font-semibold"
                  >
                    Mô phỏng IPN Thành công
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleSimulateIpn(false)}
                    className="px-3 py-2 rounded-xl bg-rose-600 text-white text-xs font-semibold"
                  >
                    Mô phỏng IPN Thất bại
                  </button>
                </>
              )}
            </div>
          </div>
        )}
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-3">
        <h2 className="font-bold text-slate-900">Sản phẩm đã đặt (Snapshot)</h2>
        <div className="divide-y divide-slate-100 text-sm">
          {order.items.map((item) => (
            <div key={item.id} className="py-3 flex items-center justify-between gap-4">
              <div>
                <div className="font-semibold text-slate-900">{item.productName}</div>
                <div className="text-xs text-slate-500">
                  {item.variantName} • SKU: <span className="font-mono">{item.sku}</span> • {formatVnd(item.unitPrice)} x {item.quantity}
                </div>
              </div>
              <div className="font-bold text-slate-900">{formatVnd(item.lineTotal)}</div>
            </div>
          ))}
        </div>
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-3">
        <h2 className="font-bold text-slate-900">Lịch sử trạng thái</h2>
        <div className="space-y-2 text-xs">
          {order.histories.map((h) => (
            <div key={h.id} className="p-3 rounded-xl bg-slate-50 flex flex-wrap justify-between gap-2">
              <div>
                <strong className="text-slate-900">{h.toStatus}</strong>
                {h.note && <span className="text-slate-600"> — {h.note}</span>}
              </div>
              <span className="text-slate-400">
                {new Date(h.createdAt).toLocaleString('vi-VN')} ({h.actorEmail ?? 'SYSTEM'})
              </span>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
