import { useCallback, useEffect, useState } from 'react';
import { Eye, RefreshCw, Search, Truck, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ApiError, apiRequest } from '../lib/api';
import type { PageResponse } from '../types/auth';
import type { OrderDetailDto, OrderStatus, OrderSummaryDto, PaymentStatus } from '../types/order';

const formatVnd = (amount: number) => new Intl.NumberFormat('vi-VN').format(amount) + ' ₫';

const ORDER_STATUS_LABELS: Record<OrderStatus, string> = {
  PENDING: 'Chờ xác nhận',
  CONFIRMED: 'Đã xác nhận',
  PROCESSING: 'Đang chuẩn bị hàng',
  SHIPPED: 'Đang giao hàng',
  DELIVERED: 'Đã giao hàng',
  DELIVERY_FAILED: 'Giao thất bại',
  COMPLETED: 'Hoàn tất',
  CANCELLED: 'Đã hủy',
  RETURN_REQUESTED: 'Yêu cầu đổi trả',
  RETURNED: 'Đã hoàn về kho',
  REFUNDED: 'Đã hoàn tiền',
};

const ALLOWED_TRANSITIONS: Partial<Record<OrderStatus, Array<{ target: OrderStatus; label: string; tone: string }>>> = {
  PENDING: [
    { target: 'CONFIRMED', label: 'Xác nhận đơn', tone: 'bg-brand-600 text-white hover:bg-brand-700' },
    { target: 'CANCELLED', label: 'Hủy đơn', tone: 'bg-rose-50 text-rose-700 border border-rose-200 hover:bg-rose-100' },
  ],
  CONFIRMED: [
    { target: 'PROCESSING', label: 'Bắt đầu chuẩn bị hàng', tone: 'bg-brand-600 text-white hover:bg-brand-700' },
    { target: 'CANCELLED', label: 'Hủy đơn', tone: 'bg-rose-50 text-rose-700 border border-rose-200 hover:bg-rose-100' },
  ],
  PROCESSING: [
    { target: 'SHIPPED', label: 'Bàn giao vận chuyển (Xuất kho)', tone: 'bg-indigo-600 text-white hover:bg-indigo-700' },
    { target: 'CANCELLED', label: 'Hủy đơn', tone: 'bg-rose-50 text-rose-700 border border-rose-200 hover:bg-rose-100' },
  ],
  SHIPPED: [
    { target: 'DELIVERED', label: 'Xác nhận đã giao', tone: 'bg-emerald-600 text-white hover:bg-emerald-700' },
    { target: 'DELIVERY_FAILED', label: 'Đánh dấu giao thất bại', tone: 'bg-amber-50 text-amber-800 border border-amber-200 hover:bg-amber-100' },
  ],
  DELIVERY_FAILED: [
    { target: 'SHIPPED', label: 'Giao lại', tone: 'bg-indigo-600 text-white hover:bg-indigo-700' },
    { target: 'RETURNED', label: 'Hoàn hàng về kho', tone: 'bg-rose-50 text-rose-700 border border-rose-200 hover:bg-rose-100' },
  ],
  DELIVERED: [
    { target: 'COMPLETED', label: 'Hoàn tất đơn hàng', tone: 'bg-emerald-600 text-white hover:bg-emerald-700' },
  ],
};

function statusBadgeClass(status: OrderStatus): string {
  switch (status) {
    case 'COMPLETED':
    case 'DELIVERED':
      return 'bg-emerald-50 text-emerald-700';
    case 'CANCELLED':
    case 'DELIVERY_FAILED':
    case 'RETURNED':
      return 'bg-rose-50 text-rose-700';
    case 'SHIPPED':
    case 'PROCESSING':
    case 'CONFIRMED':
      return 'bg-blue-50 text-brand-700';
    default:
      return 'bg-amber-50 text-amber-700';
  }
}

export function AdminOrdersPage() {
  const { hasRole } = useAuth();
  const [orders, setOrders] = useState<OrderSummaryDto[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const [statusFilter, setStatusFilter] = useState<string>('');
  const [paymentFilter, setPaymentFilter] = useState<string>('');
  const [keyword, setKeyword] = useState('');
  const [loading, setLoading] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const [selectedOrder, setSelectedOrder] = useState<OrderDetailDto | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [transitionNote, setTransitionNote] = useState('');
  const [trackingCode, setTrackingCode] = useState('');
  const [carrierName, setCarrierName] = useState('Giao hàng nhanh');
  const [updating, setUpdating] = useState(false);

  const canRead = hasRole('ADMIN') || hasRole('STAFF');
  const canWrite = hasRole('ADMIN') || hasRole('STAFF');

  const loadOrders = useCallback(async () => {
    if (!canRead) return;
    setLoading(true);
    try {
      const params = new URLSearchParams({ page: String(page), size: '15' });
      if (statusFilter) params.set('status', statusFilter);
      if (paymentFilter) params.set('paymentStatus', paymentFilter);
      if (keyword.trim()) params.set('keyword', keyword.trim());
      const res = await apiRequest<PageResponse<OrderSummaryDto>>(`/api/v1/admin/orders?${params.toString()}`);
      setOrders(res.data.items);
      setTotalPages(res.data.totalPages);
      setTotalElements(res.data.totalElements);
    } catch (err) {
      setFeedback({
        type: 'err',
        text: err instanceof ApiError ? err.message : 'Không thể tải danh sách đơn hàng',
      });
    } finally {
      setLoading(false);
    }
  }, [canRead, page, statusFilter, paymentFilter, keyword]);

  useEffect(() => {
    void loadOrders();
  }, [loadOrders]);

  const openOrderDetail = async (orderId: number) => {
    setDetailLoading(true);
    setFeedback(null);
    try {
      const res = await apiRequest<OrderDetailDto>(`/api/v1/admin/orders/${orderId}`);
      setSelectedOrder(res.data);
      setTrackingCode(res.data.trackingCode ?? '');
      setCarrierName(res.data.carrierName ?? 'Giao hàng nhanh');
      setTransitionNote('');
    } catch (err) {
      setFeedback({
        type: 'err',
        text: err instanceof ApiError ? err.message : 'Không thể tải chi tiết đơn hàng',
      });
    } finally {
      setDetailLoading(false);
    }
  };

  const handleTransition = async (targetStatus: OrderStatus) => {
    if (!selectedOrder) return;
    setUpdating(true);
    setFeedback(null);
    try {
      const res = await apiRequest<OrderDetailDto>(`/api/v1/admin/orders/${selectedOrder.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({
          targetStatus,
          note: transitionNote.trim() || undefined,
          trackingCode: targetStatus === 'SHIPPED' ? trackingCode.trim() : undefined,
          carrierName: targetStatus === 'SHIPPED' ? carrierName.trim() : undefined,
        }),
      });
      setSelectedOrder(res.data);
      setTransitionNote('');
      setFeedback({
        type: 'ok',
        text: `Đã cập nhật đơn #${res.data.orderCode} sang trạng thái ${ORDER_STATUS_LABELS[res.data.status]}`,
      });
      await loadOrders();
    } catch (err) {
      setFeedback({
        type: 'err',
        text: err instanceof ApiError ? err.message : 'Không thể cập nhật trạng thái đơn hàng',
      });
    } finally {
      setUpdating(false);
    }
  };

  if (!canRead) {
    return (
      <div className="bg-amber-50 border border-amber-200 text-amber-800 p-4 rounded-xl text-sm">
        Tài khoản của bạn không có quyền <code>ORDER_READ</code> để xem hàng đợi đơn hàng.
      </div>
    );
  }

  const nextActions = selectedOrder ? ALLOWED_TRANSITIONS[selectedOrder.status] ?? [] : [];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Hàng đợi & Xử lý đơn hàng</h2>
          <p className="text-xs text-slate-500">Tổng số đơn khớp bộ lọc: {totalElements}</p>
        </div>
        <button
          onClick={() => void loadOrders()}
          disabled={loading}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-white border border-slate-200 text-sm text-slate-700 hover:bg-slate-50"
        >
          <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
          Làm mới
        </button>
      </div>

      {feedback && (
        <div
          className={`p-3.5 rounded-xl border text-sm ${
            feedback.type === 'ok'
              ? 'bg-emerald-50 border-emerald-200 text-emerald-700'
              : 'bg-rose-50 border-rose-200 text-rose-700'
          }`}
        >
          {feedback.text}
        </div>
      )}

      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm flex flex-wrap gap-3 items-center">
        <div className="relative flex-1 min-w-[220px]">
          <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={keyword}
            onChange={(e) => {
              setPage(0);
              setKeyword(e.target.value);
            }}
            placeholder="Tìm theo mã đơn, tên người nhận, SĐT..."
            className="w-full pl-9 pr-3 py-2 rounded-xl border border-slate-300 text-sm"
          />
        </div>

        <select
          value={statusFilter}
          onChange={(e) => {
            setPage(0);
            setStatusFilter(e.target.value);
          }}
          className="px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
        >
          <option value="">Tất cả trạng thái đơn</option>
          {(Object.keys(ORDER_STATUS_LABELS) as OrderStatus[]).map((st) => (
            <option key={st} value={st}>
              {ORDER_STATUS_LABELS[st]} ({st})
            </option>
          ))}
        </select>

        <select
          value={paymentFilter}
          onChange={(e) => {
            setPage(0);
            setPaymentFilter(e.target.value);
          }}
          className="px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
        >
          <option value="">Tất cả trạng thái thanh toán</option>
          {(['UNPAID', 'PENDING', 'PAID', 'FAILED', 'CANCELLED', 'REFUND_REQUIRED'] as PaymentStatus[]).map((ps) => (
            <option key={ps} value={ps}>
              {ps}
            </option>
          ))}
        </select>
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 text-slate-600 border-b border-slate-200 text-xs uppercase">
              <tr>
                <th className="py-3 px-4">Mã đơn</th>
                <th className="py-3 px-4">Khách nhận</th>
                <th className="py-3 px-4">Tổng tiền</th>
                <th className="py-3 px-4">Thanh toán</th>
                <th className="py-3 px-4">Trạng thái đơn</th>
                <th className="py-3 px-4">Mã vận đơn</th>
                <th className="py-3 px-4">Ngày đặt</th>
                <th className="py-3 px-4 text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {orders.length === 0 ? (
                <tr>
                  <td colSpan={8} className="py-10 text-center text-slate-500">
                    {loading ? 'Đang tải đơn hàng...' : 'Không có đơn hàng nào phù hợp.'}
                  </td>
                </tr>
              ) : (
                orders.map((o) => (
                  <tr key={o.id} className="hover:bg-slate-50/70">
                    <td className="py-3 px-4 font-mono font-semibold text-slate-900">#{o.orderCode}</td>
                    <td className="py-3 px-4">
                      <div>{o.recipientName ?? '—'}</div>
                      <div className="text-xs text-slate-400">{o.itemCount} sản phẩm</div>
                    </td>
                    <td className="py-3 px-4 font-semibold text-brand-700">{formatVnd(o.totalAmount)}</td>
                    <td className="py-3 px-4">
                      <span className="text-xs font-medium text-slate-700">
                        {o.paymentMethod} •{' '}
                        <span className={o.paymentStatus === 'PAID' ? 'text-emerald-700 font-semibold' : 'text-amber-700'}>
                          {o.paymentStatus}
                        </span>
                      </span>
                    </td>
                    <td className="py-3 px-4">
                      <span className={`px-2.5 py-1 rounded-full text-xs font-semibold ${statusBadgeClass(o.status)}`}>
                        {ORDER_STATUS_LABELS[o.status]}
                      </span>
                    </td>
                    <td className="py-3 px-4 font-mono text-xs text-slate-600">{o.trackingCode ?? '—'}</td>
                    <td className="py-3 px-4 text-xs text-slate-500 whitespace-nowrap">
                      {new Date(o.createdAt).toLocaleString('vi-VN')}
                    </td>
                    <td className="py-3 px-4 text-right">
                      <button
                        type="button"
                        onClick={() => void openOrderDetail(o.id)}
                        className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-300 text-xs font-semibold text-slate-700 hover:bg-white"
                      >
                        <Eye className="h-3.5 w-3.5" />
                        Chi tiết
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {totalPages > 1 && (
          <div className="px-4 py-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-600">
            <span>
              Trang {page + 1} / {totalPages}
            </span>
            <div className="flex gap-2">
              <button
                disabled={page === 0}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                className="px-3 py-1 rounded-lg border border-slate-200 disabled:opacity-50"
              >
                Trước
              </button>
              <button
                disabled={page + 1 >= totalPages}
                onClick={() => setPage((p) => p + 1)}
                className="px-3 py-1 rounded-lg border border-slate-200 disabled:opacity-50"
              >
                Sau
              </button>
            </div>
          </div>
        )}
      </div>

      {(selectedOrder || detailLoading) && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-sm p-4"
          role="dialog"
          aria-modal="true"
        >
          <div className="w-full max-w-3xl max-h-[90vh] overflow-y-auto bg-white rounded-2xl border border-slate-200 shadow-2xl">
            <div className="sticky top-0 bg-white px-6 py-4 border-b border-slate-100 flex items-center justify-between">
              <div className="font-bold text-slate-900">
                {selectedOrder ? `Xử lý đơn hàng #${selectedOrder.orderCode}` : 'Đang tải chi tiết đơn...'}
              </div>
              <button
                type="button"
                onClick={() => setSelectedOrder(null)}
                className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            {selectedOrder && (
              <div className="p-6 space-y-6 text-sm">
                <div className="flex flex-wrap gap-2">
                  <span className={`px-3 py-1 rounded-full text-xs font-semibold ${statusBadgeClass(selectedOrder.status)}`}>
                    Đơn: {ORDER_STATUS_LABELS[selectedOrder.status]} ({selectedOrder.status})
                  </span>
                  <span className="px-3 py-1 rounded-full text-xs font-semibold bg-slate-100 text-slate-800">
                    Thanh toán ({selectedOrder.paymentMethod}): {selectedOrder.paymentStatus}
                  </span>
                  <span className="px-3 py-1 rounded-full text-xs font-semibold bg-slate-100 text-slate-700">
                    Giao: {selectedOrder.shippingMethod}
                  </span>
                </div>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <div className="p-4 rounded-xl bg-slate-50 space-y-1">
                    <div className="font-semibold text-slate-900">Thông tin nhận hàng</div>
                    <div>
                      {selectedOrder.shippingAddress.recipientName} • {selectedOrder.shippingAddress.phone}
                    </div>
                    <div className="text-xs text-slate-600">
                      {[
                        selectedOrder.shippingAddress.streetLine,
                        selectedOrder.shippingAddress.ward,
                        selectedOrder.shippingAddress.district,
                        selectedOrder.shippingAddress.province,
                      ]
                        .filter(Boolean)
                        .join(', ')}
                    </div>
                    {selectedOrder.customerNote && (
                      <div className="text-xs text-amber-800 pt-1">Ghi chú khách: {selectedOrder.customerNote}</div>
                    )}
                    {selectedOrder.trackingCode && (
                      <div className="text-xs text-brand-700 font-medium pt-1">
                        Vận đơn: <span className="font-mono">{selectedOrder.trackingCode}</span>
                        {selectedOrder.carrierName ? ` (${selectedOrder.carrierName})` : ''}
                      </div>
                    )}
                  </div>

                  <div className="p-4 rounded-xl bg-slate-50 space-y-1.5">
                    <div className="font-semibold text-slate-900">Thanh toán</div>
                    <div className="flex justify-between">
                      <span className="text-slate-600">Tạm tính:</span>
                      <span>{formatVnd(selectedOrder.subtotalAmount)}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-slate-600">Phí giao hàng:</span>
                      <span>{formatVnd(selectedOrder.shippingFee)}</span>
                    </div>
                    <div className="flex justify-between font-bold text-slate-900 border-t border-slate-200 pt-1.5">
                      <span>Tổng cộng:</span>
                      <span className="text-brand-700">{formatVnd(selectedOrder.totalAmount)}</span>
                    </div>
                  </div>
                </div>

                <div>
                  <div className="font-semibold text-slate-900 mb-2">Sản phẩm trong đơn</div>
                  <div className="border border-slate-200 rounded-xl divide-y divide-slate-100">
                    {selectedOrder.items.map((item) => (
                      <div key={item.id} className="p-3 flex items-center justify-between gap-3">
                        <div>
                          <div className="font-medium text-slate-900">
                            {item.productName} ({item.variantName})
                          </div>
                          <div className="text-xs text-slate-500">
                            SKU: {item.sku} • SL: {item.quantity} × {formatVnd(item.unitPrice)}
                          </div>
                        </div>
                        <div className="font-semibold text-slate-900">{formatVnd(item.lineTotal)}</div>
                      </div>
                    ))}
                  </div>
                </div>

                {canWrite && nextActions.length > 0 && (
                  <div className="p-4 rounded-xl border border-brand-200 bg-brand-50/40 space-y-3">
                    <div className="font-semibold text-slate-900 flex items-center gap-2">
                      <Truck className="h-4 w-4 text-brand-600" />
                      Chuyển trạng thái xử lý đơn hàng
                    </div>

                    {(selectedOrder.status === 'PROCESSING' || selectedOrder.status === 'DELIVERY_FAILED') && (
                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                        <div>
                          <label className="block text-xs font-medium text-slate-700 mb-1">
                            Mã vận đơn * (bắt buộc khi bàn giao vận chuyển)
                          </label>
                          <input
                            value={trackingCode}
                            onChange={(e) => setTrackingCode(e.target.value)}
                            placeholder="VD: GHN-2026-000123"
                            className="w-full px-3 py-2 rounded-lg border border-slate-300 bg-white text-sm"
                          />
                        </div>
                        <div>
                          <label className="block text-xs font-medium text-slate-700 mb-1">Đơn vị vận chuyển</label>
                          <input
                            value={carrierName}
                            onChange={(e) => setCarrierName(e.target.value)}
                            placeholder="Giao hàng nhanh / Viettel Post..."
                            className="w-full px-3 py-2 rounded-lg border border-slate-300 bg-white text-sm"
                          />
                        </div>
                      </div>
                    )}

                    <div>
                      <label className="block text-xs font-medium text-slate-700 mb-1">Ghi chú xử lý / Lý do</label>
                      <input
                        value={transitionNote}
                        onChange={(e) => setTransitionNote(e.target.value)}
                        placeholder="Nhập ghi chú lưu vào lịch sử xử lý đơn..."
                        className="w-full px-3 py-2 rounded-lg border border-slate-300 bg-white text-sm"
                      />
                    </div>

                    {selectedOrder.status === 'PENDING' &&
                      selectedOrder.paymentMethod === 'VNPAY' &&
                      selectedOrder.paymentStatus !== 'PAID' && (
                        <div className="text-xs text-amber-800 bg-amber-50 border border-amber-200 rounded-lg p-2.5">
                          Đơn VNPay chưa có trạng thái PAID nên hệ thống sẽ chặn thao tác Xác nhận đơn cho tới khi thanh toán thành công.
                        </div>
                      )}

                    <div className="flex flex-wrap gap-2">
                      {nextActions.map((act) => (
                        <button
                          key={act.target}
                          type="button"
                          disabled={updating}
                          onClick={() => void handleTransition(act.target)}
                          className={`px-4 py-2 rounded-xl text-xs font-semibold disabled:opacity-50 ${act.tone}`}
                        >
                          {act.label}
                        </button>
                      ))}
                    </div>
                  </div>
                )}

                <div>
                  <div className="font-semibold text-slate-900 mb-2">Lịch sử trạng thái</div>
                  <div className="space-y-2 border-l-2 border-slate-200 pl-4">
                    {selectedOrder.histories.map((h) => (
                      <div key={h.id} className="text-xs">
                        <div className="font-semibold text-slate-800">
                          {h.fromStatus ? `${h.fromStatus} → ` : ''}
                          {h.toStatus}
                          {h.actorEmail ? ` • ${h.actorEmail}` : ''}
                        </div>
                        {h.note && <div className="text-slate-600">{h.note}</div>}
                        <div className="text-slate-400">{new Date(h.createdAt).toLocaleString('vi-VN')}</div>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
