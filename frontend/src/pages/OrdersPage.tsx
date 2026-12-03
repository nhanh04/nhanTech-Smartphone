import { useEffect, useState } from 'react';
import { ClipboardList, Truck } from 'lucide-react';
import { Link } from 'react-router-dom';
import { apiRequest } from '../lib/api';
import type { PageResponse } from '../types/auth';
import type { OrderSummaryDto } from '../types/order';

const formatVnd = (amount: number) => new Intl.NumberFormat('vi-VN').format(amount) + ' ₫';

export function OrdersPage() {
  const [orders, setOrders] = useState<OrderSummaryDto[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiRequest<PageResponse<OrderSummaryDto>>('/api/v1/orders?size=20')
      .then((res) => setOrders(res.data.items))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-slate-900">Đơn hàng của tôi</h1>
        <Link to="/san-pham" className="text-sm text-brand-600 font-medium hover:underline">
          Tiếp tục mua sắm →
        </Link>
      </div>

      {loading ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-10 text-center text-sm text-slate-500">
          Đang tải danh sách đơn hàng...
        </div>
      ) : orders.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center space-y-3">
          <ClipboardList className="h-12 w-12 text-slate-300 mx-auto" />
          <div className="font-medium text-slate-700">Bạn chưa có đơn hàng nào</div>
          <Link to="/san-pham" className="inline-block px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold">
            Mua sắm ngay
          </Link>
        </div>
      ) : (
        <div className="space-y-3">
          {orders.map((o) => (
            <Link
              key={o.id}
              to={`/don-hang/${o.id}`}
              className="block bg-white rounded-2xl border border-slate-200 p-5 hover:border-brand-500 shadow-sm transition-all"
            >
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <div className="font-bold text-slate-900">Đơn #{o.orderCode}</div>
                  <div className="text-xs text-slate-500 mt-0.5">
                    {new Date(o.createdAt).toLocaleString('vi-VN')} • {o.itemCount} sản phẩm • {o.paymentMethod}
                  </div>
                  {o.trackingCode && (
                    <div className="inline-flex items-center gap-1.5 mt-1.5 px-2.5 py-0.5 rounded-lg bg-indigo-50 text-indigo-700 text-xs font-medium">
                      <Truck className="h-3.5 w-3.5" />
                      Mã vận đơn: <span className="font-mono font-semibold">{o.trackingCode}</span>
                    </div>
                  )}
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <span className="px-2.5 py-1 rounded-full text-xs font-semibold bg-slate-100 text-slate-800">
                    Đơn: {o.status}
                  </span>
                  <span
                    className={`px-2.5 py-1 rounded-full text-xs font-semibold ${
                      o.paymentStatus === 'PAID'
                        ? 'bg-emerald-50 text-emerald-700'
                        : o.paymentStatus === 'FAILED' || o.paymentStatus === 'REFUND_REQUIRED'
                        ? 'bg-rose-50 text-rose-700'
                        : 'bg-amber-50 text-amber-700'
                    }`}
                  >
                    TT: {o.paymentStatus}
                  </span>
                  <span className="text-base font-bold text-rose-600 ml-2">{formatVnd(o.totalAmount)}</span>
                </div>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
