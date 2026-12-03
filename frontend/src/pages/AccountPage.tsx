import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Crosshair, MapPin, Pencil, Plus, Star, Trash2 } from 'lucide-react';
import { AddressFormPanel } from '../components/AddressFormPanel';
import { useAuth } from '../context/AuthContext';
import { ApiError, apiRequest } from '../lib/api';
import type { UserProfile } from '../types/auth';
import type { AddressDto, SaveAddressPayload } from '../types/storefront';

export function AccountPage() {
  const { user, refreshProfile } = useAuth();
  const isAdminAccount = user?.roles.includes('ADMIN') ?? false;
  const [fullName, setFullName] = useState(user?.fullName ?? '');
  const [phone, setPhone] = useState(user?.phone ?? '');
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const [addresses, setAddresses] = useState<AddressDto[]>([]);
  const [showAddrForm, setShowAddrForm] = useState(false);
  const [editingAddr, setEditingAddr] = useState<AddressDto | null>(null);

  const loadAddresses = useCallback(async () => {
    if (isAdminAccount) return;
    try {
      const res = await apiRequest<AddressDto[]>('/api/v1/users/me/addresses');
      setAddresses(res.data);
    } catch {
      // Ignore if unauthenticated
    }
  }, [isAdminAccount]);

  useEffect(() => {
    void loadAddresses();
  }, [loadAddresses]);

  if (!user) return null;

  const handleSaveProfile = async (e: FormEvent) => {
    e.preventDefault();
    setMessage(null);
    setError(null);
    setSaving(true);
    try {
      const res = await apiRequest<UserProfile>('/api/v1/users/me', {
        method: 'PUT',
        body: JSON.stringify({ fullName, phone: phone.trim() }),
      });
      await refreshProfile();
      setMessage(res.message);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Cập nhật thất bại');
    } finally {
      setSaving(false);
    }
  };

  const handleSaveAddress = async (payload: SaveAddressPayload) => {
    setError(null);
    setMessage(null);
    try {
      if (editingAddr) {
        await apiRequest(`/api/v1/users/me/addresses/${editingAddr.id}`, {
          method: 'PUT',
          body: JSON.stringify(payload),
        });
        setMessage('Đã cập nhật địa chỉ giao hàng');
      } else {
        await apiRequest('/api/v1/users/me/addresses', {
          method: 'POST',
          body: JSON.stringify(payload),
        });
        setMessage('Đã thêm địa chỉ giao hàng');
      }
      setEditingAddr(null);
      setShowAddrForm(false);
      await loadAddresses();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Lưu địa chỉ thất bại');
    }
  };

  const handleSetDefault = async (id: number) => {
    await apiRequest(`/api/v1/users/me/addresses/${id}/default`, { method: 'PATCH' });
    await loadAddresses();
  };

  const handleDeleteAddress = async (id: number) => {
    await apiRequest(`/api/v1/users/me/addresses/${id}`, { method: 'DELETE' });
    await loadAddresses();
  };

  return (
    <div className="max-w-4xl mx-auto py-10 px-4 space-y-6">
      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
          {error}
        </div>
      )}
      {message && (
        <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-700 text-sm">
          {message}
        </div>
      )}

      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-4">
          <div>
            <h1 className="text-xl font-bold text-slate-900">Hồ sơ cá nhân</h1>
            <p className="text-sm text-slate-500">{user.email}</p>
          </div>
          <div className="flex gap-2">
            {user.roles.map((r) => (
              <span key={r} className="px-2.5 py-1 rounded-full text-xs font-semibold bg-brand-50 text-brand-700">
                {r}
              </span>
            ))}
          </div>
        </div>

        <form onSubmit={handleSaveProfile} className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Họ và tên</label>
            <input
              type="text"
              required
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Số điện thoại *</label>
            <input
              type="tel"
              required
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="0901234567"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm"
            />
          </div>
          <div className="sm:col-span-2 flex justify-end">
            <button
              type="submit"
              disabled={saving}
              className="px-5 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700 disabled:opacity-60"
            >
              {saving ? 'Đang lưu...' : 'Lưu thông tin'}
            </button>
          </div>
        </form>
      </div>

      {!isAdminAccount && (
      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <MapPin className="h-5 w-5 text-brand-600" />
            <h2 className="text-lg font-bold text-slate-900">Sổ địa chỉ giao hàng</h2>
          </div>
          <button
            type="button"
            onClick={() => {
              setEditingAddr(null);
              setShowAddrForm(true);
            }}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-slate-900 text-white text-xs font-medium"
          >
            <Plus className="h-3.5 w-3.5" />
            Thêm địa chỉ mới
          </button>
        </div>

        {showAddrForm && (
          <AddressFormPanel
            key={editingAddr?.id ?? 'new'}
            initial={editingAddr}
            onSubmit={handleSaveAddress}
            onCancel={() => {
              setEditingAddr(null);
              setShowAddrForm(false);
            }}
          />
        )}

        {addresses.length === 0 ? (
          <p className="text-sm text-slate-500">Bạn chưa lưu địa chỉ giao hàng nào.</p>
        ) : (
          <div className="space-y-3">
            {addresses.map((addr) => (
              <div
                key={addr.id}
                className="p-4 rounded-xl border border-slate-200 flex flex-wrap items-center justify-between gap-3"
              >
                <div>
                  <div className="font-semibold text-sm text-slate-900 flex flex-wrap items-center gap-2">
                    <span>{addr.recipientName}</span>
                    <span className="text-slate-400 font-normal">• {addr.phone}</span>
                    {addr.defaultAddress && (
                      <span className="px-2 py-0.5 rounded-full text-[11px] bg-emerald-50 text-emerald-700 font-medium">
                        Mặc định
                      </span>
                    )}
                    {addr.locationSource === 'GPS' && addr.latitude != null && addr.longitude != null && (
                      <a
                        href={`https://www.google.com/maps?q=${addr.latitude},${addr.longitude}`}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[11px] bg-blue-50 text-brand-700 font-medium hover:underline"
                      >
                        <Crosshair className="h-3 w-3" />
                        GPS ({addr.latitude.toFixed(4)}, {addr.longitude.toFixed(4)})
                      </a>
                    )}
                  </div>
                  <div className="text-xs text-slate-600 mt-1">
                    {[addr.streetLine, addr.ward, addr.district, addr.province].filter(Boolean).join(', ')}
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  {!addr.defaultAddress && (
                    <button
                      type="button"
                      onClick={() => void handleSetDefault(addr.id)}
                      className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg border border-slate-200 text-xs hover:bg-slate-50"
                    >
                      <Star className="h-3.5 w-3.5 text-amber-500" />
                      Đặt mặc định
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      setEditingAddr(addr);
                      setShowAddrForm(true);
                    }}
                    className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-50"
                    title="Sửa"
                  >
                    <Pencil className="h-3.5 w-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleDeleteAddress(addr.id)}
                    className="p-1.5 rounded-lg border border-rose-200 text-rose-600 hover:bg-rose-50"
                    title="Xóa"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
      )}
    </div>
  );
}
