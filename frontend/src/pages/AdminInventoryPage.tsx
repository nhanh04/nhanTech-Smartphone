import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { ArrowDownUp, RefreshCw, Warehouse } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ApiError, apiRequest } from '../lib/api';
import type { PageResponse } from '../types/auth';
import type {
  InventoryItemDto,
  MovementType,
  StockMovementDto,
  WarehouseDto,
} from '../types/catalog';

export function AdminInventoryPage() {
  const { hasPermission } = useAuth();
  const canWrite = hasPermission('INVENTORY_WRITE');

  const [warehouses, setWarehouses] = useState<WarehouseDto[]>([]);
  const [items, setItems] = useState<InventoryItemDto[]>([]);
  const [movements, setMovements] = useState<StockMovementDto[]>([]);
  const [keyword, setKeyword] = useState('');
  const [selectedItem, setSelectedItem] = useState<InventoryItemDto | null>(null);

  const [movementType, setMovementType] = useState<MovementType>('INBOUND');
  const [quantity, setQuantity] = useState('10');
  const [reason, setReason] = useState('');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [loading, setLoading] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const q = keyword.trim() ? `?size=50&keyword=${encodeURIComponent(keyword.trim())}` : '?size=50';
      const [wRes, iRes, mRes] = await Promise.all([
        apiRequest<WarehouseDto[]>('/api/v1/admin/warehouses'),
        apiRequest<PageResponse<InventoryItemDto>>(`/api/v1/admin/inventory${q}`),
        apiRequest<PageResponse<StockMovementDto>>('/api/v1/admin/inventory/movements?size=20'),
      ]);
      setWarehouses(wRes.data);
      setItems(iRes.data.items);
      setMovements(mRes.data.items);
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Lỗi tải tồn kho' });
    } finally {
      setLoading(false);
    }
  }, [keyword]);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const handleAdjust = async (e: FormEvent) => {
    e.preventDefault();
    if (!selectedItem) return;
    setFeedback(null);
    try {
      await apiRequest<InventoryItemDto>('/api/v1/admin/inventory/adjust', {
        method: 'POST',
        body: JSON.stringify({
          warehouseId: selectedItem.warehouseId,
          variantId: selectedItem.variantId,
          movementType,
          quantity: Number(quantity),
          reason,
        }),
      });
      setFeedback({ type: 'ok', text: `Đã cập nhật tồn kho cho SKU ${selectedItem.sku}` });
      setSelectedItem(null);
      setReason('');
      await loadData();
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Điều chỉnh kho thất bại' });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2 text-sm text-slate-700 bg-white px-4 py-2 rounded-xl border border-slate-200">
          <Warehouse className="h-4 w-4 text-brand-600" />
          <span>
            Kho đang hoạt động:{' '}
            <strong>{warehouses.map((w) => `${w.name} (${w.code})`).join(', ') || 'MAIN'}</strong>
          </span>
        </div>
        <button
          onClick={() => void loadData()}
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

      {selectedItem && canWrite && (
        <form
          onSubmit={handleAdjust}
          className="bg-white rounded-2xl border border-brand-200 p-5 shadow-sm space-y-4"
        >
          <div className="flex items-center justify-between">
            <div>
              <h2 className="font-semibold text-slate-900">
                Điều chỉnh tồn kho: {selectedItem.productName} — {selectedItem.variantName}
              </h2>
              <p className="text-xs text-slate-500">
                SKU: {selectedItem.sku} • Tồn thực hiện tại: {selectedItem.onHandQuantity} • Đang giữ:{' '}
                {selectedItem.reservedQuantity} • Có thể bán: {selectedItem.availableQuantity}
              </p>
            </div>
            <button
              type="button"
              onClick={() => setSelectedItem(null)}
              className="text-xs text-slate-500 hover:text-slate-800"
            >
              Đóng
            </button>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-4 gap-3">
            <select
              value={movementType}
              onChange={(e) => setMovementType(e.target.value as MovementType)}
              className="px-3 py-2 rounded-xl border border-slate-300 text-sm"
            >
              <option value="INBOUND">INBOUND (Nhập kho +)</option>
              <option value="OUTBOUND">OUTBOUND (Xuất kho -)</option>
              <option value="ADJUSTMENT">ADJUSTMENT (Kiểm kê +/-)</option>
            </select>
            <input
              required
              type="number"
              value={quantity}
              onChange={(e) => setQuantity(e.target.value)}
              placeholder="Số lượng *"
              className="px-3 py-2 rounded-xl border border-slate-300 text-sm"
            />
            <input
              required
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              placeholder="Lý do nhập/xuất/điều chỉnh *"
              className="md:col-span-2 px-3 py-2 rounded-xl border border-slate-300 text-sm"
            />
          </div>

          <div className="flex justify-end">
            <button
              type="submit"
              className="px-5 py-2 rounded-xl bg-brand-600 text-white text-sm font-medium hover:bg-brand-700"
            >
              Xác nhận cập nhật kho
            </button>
          </div>
        </form>
      )}

      <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="font-semibold text-slate-900">Tồn kho theo biến thể</h2>
          <input
            type="text"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Tìm SKU hoặc tên sản phẩm..."
            className="px-3.5 py-2 rounded-xl border border-slate-300 text-sm w-64"
          />
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 text-slate-600 border-b border-slate-200">
              <tr>
                <th className="py-2.5 px-3">SKU</th>
                <th className="py-2.5 px-3">Sản phẩm / Biến thể</th>
                <th className="py-2.5 px-3 text-right">Tồn thực</th>
                <th className="py-2.5 px-3 text-right">Đang giữ</th>
                <th className="py-2.5 px-3 text-right">Có thể bán</th>
                <th className="py-2.5 px-3 text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {items.map((item) => (
                <tr key={item.inventoryId} className="hover:bg-slate-50">
                  <td className="py-2.5 px-3 font-mono text-xs font-semibold">{item.sku}</td>
                  <td className="py-2.5 px-3">
                    <div className="font-medium">{item.productName}</div>
                    <div className="text-xs text-slate-500">{item.variantName}</div>
                  </td>
                  <td className="py-2.5 px-3 text-right">{item.onHandQuantity}</td>
                  <td className="py-2.5 px-3 text-right text-amber-700">{item.reservedQuantity}</td>
                  <td className="py-2.5 px-3 text-right font-bold text-emerald-700">
                    {item.availableQuantity}
                  </td>
                  <td className="py-2.5 px-3 text-right">
                    {canWrite && (
                      <button
                        onClick={() => setSelectedItem(item)}
                        className="inline-flex items-center gap-1 px-3 py-1 rounded-lg border border-slate-300 text-xs font-medium hover:bg-white"
                      >
                        <ArrowDownUp className="h-3.5 w-3.5" />
                        Nhập / Xuất
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-3">
        <h2 className="font-semibold text-slate-900">Lịch sử biến động kho (StockMovement)</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead className="bg-slate-50 text-slate-600 border-b border-slate-200">
              <tr>
                <th className="py-2 px-3">Thời gian</th>
                <th className="py-2 px-3">SKU</th>
                <th className="py-2 px-3">Loại</th>
                <th className="py-2 px-3 text-right">Thay đổi</th>
                <th className="py-2 px-3 text-right">Trước → Sau</th>
                <th className="py-2 px-3">Lý do</th>
                <th className="py-2 px-3">Người thực hiện</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {movements.map((m) => (
                <tr key={m.id}>
                  <td className="py-2 px-3 whitespace-nowrap text-slate-500">
                    {new Date(m.createdAt).toLocaleString('vi-VN')}
                  </td>
                  <td className="py-2 px-3 font-mono font-semibold">{m.sku}</td>
                  <td className="py-2 px-3">{m.movementType}</td>
                  <td
                    className={`py-2 px-3 text-right font-semibold ${
                      m.quantityDelta >= 0 ? 'text-emerald-700' : 'text-rose-600'
                    }`}
                  >
                    {m.quantityDelta >= 0 ? `+${m.quantityDelta}` : m.quantityDelta}
                  </td>
                  <td className="py-2 px-3 text-right">
                    {m.beforeOnHand} → <strong>{m.afterOnHand}</strong>
                  </td>
                  <td className="py-2 px-3 text-slate-700">{m.reason}</td>
                  <td className="py-2 px-3 text-slate-500">{m.actorEmail ?? 'SYSTEM'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
