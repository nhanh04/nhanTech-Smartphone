import { Clock } from 'lucide-react';
import { Link, useSearchParams } from 'react-router-dom';

export function VnpayReturnPage() {
  const [searchParams] = useSearchParams();
  const txnRef = searchParams.get('vnp_TxnRef') ?? '—';
  const responseCode = searchParams.get('vnp_ResponseCode') ?? '—';

  return (
    <div className="max-w-lg mx-auto my-14 px-4">
      <div className="bg-white rounded-3xl border border-slate-200 p-8 shadow-sm text-center space-y-4">
        <Clock className="h-12 w-12 text-brand-600 mx-auto" />
        <h1 className="text-xl font-bold text-slate-900">Đã quay lại từ cổng VNPay</h1>
        <p className="text-sm text-slate-600 leading-relaxed">
          Mã tham chiếu: <strong className="font-mono">{txnRef}</strong> • Mã phản hồi trình duyệt:{' '}
          <strong className="font-mono">{responseCode}</strong>.
        </p>
        <div className="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-amber-800 text-xs text-left">
          Lưu ý (BR-06): Trang chuyển hướng trình duyệt chỉ mang tính thông báo. Trạng thái thanh toán
          chính thức của đơn hàng chỉ được cập nhật sau khi backend xác minh chữ ký VNPay IPN.
        </div>
        <Link
          to="/don-hang"
          className="inline-block px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
        >
          Kiểm tra trạng thái trong Đơn hàng của tôi
        </Link>
      </div>
    </div>
  );
}
