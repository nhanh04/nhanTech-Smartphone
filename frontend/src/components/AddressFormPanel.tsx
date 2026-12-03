import { useEffect, useState, type FormEvent } from 'react';
import { Crosshair, ExternalLink, Keyboard, Loader2, MapPin, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import type { AddressDto, SaveAddressPayload } from '../types/storefront';

interface AddressFormPanelProps {
  initial?: AddressDto | null;
  defaultChecked?: boolean;
  submitLabel?: string;
  onSubmit: (payload: SaveAddressPayload) => Promise<void>;
  onCancel?: () => void;
}

interface NominatimResponse {
  address?: {
    house_number?: string;
    road?: string;
    neighbourhood?: string;
    quarter?: string;
    suburb?: string;
    village?: string;
    ward?: string;
    city?: string;
    state?: string;
    province?: string;
  };
}

interface BigDataCloudResponse {
  locality?: string;
  city?: string;
  principalSubdivision?: string;
}

async function reverseGeocode(lat: number, lon: number): Promise<{
  province: string;
  ward: string;
  streetName: string;
  houseNumber: string;
}> {
  try {
    const res = await fetch(
      `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${lat}&lon=${lon}&accept-language=vi&addressdetails=1`
    );
    if (res.ok) {
      const data = (await res.json()) as NominatimResponse;
      const a = data.address ?? {};
      const province = a.city || a.state || a.province || '';
      const ward = a.quarter || a.ward || a.village || a.neighbourhood || a.suburb || '';
      const streetName = a.road || '';
      const houseNumber = a.house_number || '';
      if (province || ward || streetName) {
        return { province, ward, streetName, houseNumber };
      }
    }
  } catch {
    // Fallback below
  }

  try {
    const res = await fetch(
      `https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${lat}&longitude=${lon}&localityLanguage=vi`
    );
    if (res.ok) {
      const data = (await res.json()) as BigDataCloudResponse;
      return {
        province: data.principalSubdivision || data.city || '',
        ward: data.locality || '',
        streetName: '',
        houseNumber: '',
      };
    }
  } catch {
    // Ignore offline fallback
  }

  return {
    province: '',
    ward: '',
    streetName: '',
    houseNumber: '',
  };
}

export function AddressFormPanel({
  initial,
  defaultChecked = false,
  submitLabel = 'Lưu địa chỉ',
  onSubmit,
  onCancel,
}: AddressFormPanelProps) {
  const { user } = useAuth();
  const [mode, setMode] = useState<'MANUAL' | 'GPS'>(
    initial?.locationSource === 'GPS' ? 'GPS' : 'MANUAL'
  );
  const [recipientName, setRecipientName] = useState(
    initial?.recipientName ?? user?.fullName ?? ''
  );
  const [phone, setPhone] = useState(initial?.phone ?? user?.phone ?? '');

  useEffect(() => {
    if (!initial && user) {
      setRecipientName((prev) => (prev.trim() ? prev : user.fullName ?? ''));
      setPhone((prev) => (prev.trim() ? prev : user.phone ?? ''));
    }
  }, [initial, user]);
  const [province, setProvince] = useState(initial?.province ?? '');
  const [ward, setWard] = useState(initial?.ward ?? '');
  const [streetName, setStreetName] = useState(initial?.streetLine ?? '');
  const [houseNumber, setHouseNumber] = useState('');
  const [defaultAddress, setDefaultAddress] = useState(initial?.defaultAddress ?? defaultChecked);
  const [latitude, setLatitude] = useState<number | null>(initial?.latitude ?? null);
  const [longitude, setLongitude] = useState<number | null>(initial?.longitude ?? null);

  // Popup state for mini Google Map + editable GPS fields
  const [mapPopupOpen, setMapPopupOpen] = useState(false);
  const [locating, setLocating] = useState(false);
  const [geoError, setGeoError] = useState<string | null>(null);
  const [popupLat, setPopupLat] = useState<number | null>(initial?.latitude ?? null);
  const [popupLon, setPopupLon] = useState<number | null>(initial?.longitude ?? null);
  const [popupProvince, setPopupProvince] = useState('');
  const [popupWard, setPopupWard] = useState('');
  const [popupStreetName, setPopupStreetName] = useState('');
  const [popupHouseNumber, setPopupHouseNumber] = useState('');

  const [submitting, setSubmitting] = useState(false);

  const detectCurrentLocation = () => {
    setGeoError(null);
    setMapPopupOpen(true);

    if (!('geolocation' in navigator)) {
      setGeoError('Trình duyệt không hỗ trợ định vị GPS. Vui lòng nhập thủ công.');
      return;
    }

    setLocating(true);
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        const lat = pos.coords.latitude;
        const lon = pos.coords.longitude;
        setPopupLat(lat);
        setPopupLon(lon);

        const resolved = await reverseGeocode(lat, lon);
        setPopupProvince(resolved.province);
        setPopupWard(resolved.ward);
        setPopupStreetName(resolved.streetName);
        setPopupHouseNumber(resolved.houseNumber);
        setLocating(false);
      },
      (err) => {
        setLocating(false);
        if (err.code === err.PERMISSION_DENIED) {
          setGeoError('Bạn chưa cấp quyền Vị trí cho trình duyệt. Vui lòng bật quyền Vị trí hoặc nhập thủ công.');
        } else {
          setGeoError('Không thể xác định vị trí hiện tại. Bạn có thể thử lại hoặc nhập thủ công.');
        }
      },
      { enableHighAccuracy: true, timeout: 12000, maximumAge: 0 }
    );
  };

  const handleOpenMapPopup = () => {
    setMode('GPS');
    setPopupProvince(province);
    setPopupWard(ward);
    setPopupStreetName(streetName);
    setPopupHouseNumber(houseNumber);
    detectCurrentLocation();
  };

  const handleConfirmPopupLocation = () => {
    const hasCoords = popupLat != null && popupLon != null;
    setMode(hasCoords ? 'GPS' : 'MANUAL');
    setLatitude(popupLat);
    setLongitude(popupLon);
    setProvince(popupProvince.trim());
    setWard(popupWard.trim());
    setStreetName(popupStreetName.trim());
    setHouseNumber(popupHouseNumber.trim());
    setMapPopupOpen(false);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const combinedStreetLine = [houseNumber.trim(), streetName.trim()].filter(Boolean).join(' ');
      await onSubmit({
        recipientName,
        phone,
        province,
        district: '',
        ward,
        streetLine: combinedStreetLine,
        defaultAddress,
        latitude: mode === 'GPS' ? latitude : null,
        longitude: mode === 'GPS' ? longitude : null,
        locationSource: mode,
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <form onSubmit={handleSubmit} className="p-4 rounded-xl bg-slate-50 border border-slate-200 space-y-4">
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => {
              setMode('MANUAL');
              setGeoError(null);
            }}
            className={`inline-flex items-center gap-2 px-3.5 py-2 rounded-xl border text-xs font-semibold transition-colors ${
              mode === 'MANUAL'
                ? 'border-brand-600 bg-white text-brand-700 ring-1 ring-brand-600'
                : 'border-slate-200 bg-white/80 text-slate-700 hover:bg-white'
            }`}
          >
            <Keyboard className="h-4 w-4 shrink-0" />
            Nhập thủ công
          </button>

          <button
            type="button"
            onClick={handleOpenMapPopup}
            className={`inline-flex items-center gap-2 px-3.5 py-2 rounded-xl border text-xs font-semibold transition-colors ${
              mode === 'GPS'
                ? 'border-brand-600 bg-white text-brand-700 ring-1 ring-brand-600'
                : 'border-slate-200 bg-white/80 text-slate-700 hover:bg-white'
            }`}
          >
            <Crosshair className="h-4 w-4 shrink-0 text-emerald-600" />
            Lấy địa chỉ hiện tại
          </button>
        </div>

        {mode === 'GPS' && latitude != null && longitude != null && (
          <div className="flex flex-wrap items-center justify-between gap-2 px-3 py-2 rounded-lg bg-emerald-50 border border-emerald-200 text-xs text-emerald-800">
            <span className="inline-flex items-center gap-1.5 font-medium">
              <MapPin className="h-3.5 w-3.5 text-emerald-600" />
              Đã chọn vị trí từ bản đồ ({latitude.toFixed(5)}, {longitude.toFixed(5)}) — bạn có thể sửa lại các ô bên dưới nếu cần.
            </span>
            <button
              type="button"
              onClick={handleOpenMapPopup}
              className="font-semibold underline text-emerald-700 hover:text-emerald-900"
            >
              Mở lại bản đồ
            </button>
          </div>
        )}

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <input
            required
            value={recipientName}
            onChange={(e) => setRecipientName(e.target.value)}
            placeholder="Tên người nhận *"
            className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
          />
          <input
            required
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
            placeholder="Số điện thoại *"
            className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
          />
          <input
            required
            value={province}
            onChange={(e) => setProvince(e.target.value)}
            placeholder="Tỉnh / Thành phố *"
            className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
          />
          <input
            required
            value={ward}
            onChange={(e) => setWard(e.target.value)}
            placeholder="Phường / Xã *"
            className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
          />
          <input
            required
            value={streetName}
            onChange={(e) => setStreetName(e.target.value)}
            placeholder="Tên đường *"
            className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
          />
          <input
            value={houseNumber}
            onChange={(e) => setHouseNumber(e.target.value)}
            placeholder="Số nhà (VD: Số 12, hẻm 5)"
            className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
          />
        </div>
        {!initial && user && (user.fullName || user.phone) && (
          <p className="text-[11px] text-slate-500">
            Tên người nhận và số điện thoại được lấy sẵn từ tài khoản của bạn (có thể chỉnh sửa nếu giao cho người khác).
          </p>
        )}

        <label className="flex items-center gap-2 text-sm text-slate-700">
          <input
            type="checkbox"
            checked={defaultAddress}
            onChange={(e) => setDefaultAddress(e.target.checked)}
          />
          Đặt làm địa chỉ mặc định
        </label>

        <div className="flex justify-end gap-2">
          {onCancel && (
            <button
              type="button"
              onClick={onCancel}
              className="px-4 py-1.5 rounded-lg border border-slate-300 text-xs font-medium bg-white"
            >
              Hủy
            </button>
          )}
          <button
            type="submit"
            disabled={submitting}
            className="px-4 py-1.5 rounded-lg bg-brand-600 text-white text-xs font-semibold disabled:opacity-60"
          >
            {submitting ? 'Đang lưu...' : submitLabel}
          </button>
        </div>
      </form>

      {mapPopupOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-sm p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Xác nhận vị trí hiện tại"
        >
          <div className="w-full max-w-xl bg-white rounded-2xl border border-slate-200 shadow-2xl overflow-hidden">
            <div className="flex items-center justify-between px-5 py-3.5 border-b border-slate-100">
              <div className="flex items-center gap-2 font-semibold text-slate-900 text-sm">
                <MapPin className="h-4 w-4 text-brand-600" />
                Lấy địa chỉ hiện tại trên Google Maps
              </div>
              <button
                type="button"
                onClick={() => setMapPopupOpen(false)}
                className="p-1 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100"
                aria-label="Đóng"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="p-5 space-y-4">
              {locating ? (
                <div className="h-56 rounded-xl border border-slate-200 bg-slate-50 flex flex-col items-center justify-center gap-2 text-sm text-slate-600">
                  <Loader2 className="h-6 w-6 animate-spin text-brand-600" />
                  Đang định vị vị trí của bạn...
                </div>
              ) : geoError ? (
                <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm space-y-2">
                  <div>{geoError}</div>
                  <button
                    type="button"
                    onClick={detectCurrentLocation}
                    className="px-3 py-1.5 rounded-lg bg-white border border-rose-300 text-xs font-semibold text-rose-700 hover:bg-rose-50"
                  >
                    Thử định vị lại
                  </button>
                </div>
              ) : popupLat != null && popupLon != null ? (
                <div className="space-y-2">
                  <div className="relative h-56 rounded-xl overflow-hidden border border-slate-200 bg-slate-100">
                    <iframe
                      title="Bản đồ vị trí hiện tại"
                      src={`https://maps.google.com/maps?q=${popupLat},${popupLon}&hl=vi&z=16&output=embed`}
                      className="w-full h-full border-0"
                      loading="lazy"
                      referrerPolicy="no-referrer-when-downgrade"
                    />
                  </div>
                  <div className="flex items-center justify-between text-xs text-slate-500">
                    <span>
                      Tọa độ: {popupLat.toFixed(6)}, {popupLon.toFixed(6)}
                    </span>
                    <div className="flex items-center gap-3">
                      <button
                        type="button"
                        onClick={detectCurrentLocation}
                        className="font-semibold text-brand-600 hover:underline"
                      >
                        Định vị lại
                      </button>
                      <a
                        href={`https://www.google.com/maps?q=${popupLat},${popupLon}`}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex items-center gap-1 font-medium hover:underline"
                      >
                        Mở Google Maps
                        <ExternalLink className="h-3 w-3" />
                      </a>
                    </div>
                  </div>
                </div>
              ) : null}

              <div className="space-y-2">
                <p className="text-xs text-slate-500">
                  Hệ thống tự điền Tỉnh/TP, Phường/Xã và Tên đường. Nếu vị trí chưa chính xác, bạn có thể sửa trực tiếp các ô bên dưới và nhập thêm số nhà:
                </p>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-medium text-slate-700 mb-1">
                      Tỉnh / Thành phố *
                    </label>
                    <input
                      value={popupProvince}
                      onChange={(e) => setPopupProvince(e.target.value)}
                      placeholder="Nhập Tỉnh / Thành phố"
                      className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-slate-700 mb-1">
                      Phường / Xã *
                    </label>
                    <input
                      value={popupWard}
                      onChange={(e) => setPopupWard(e.target.value)}
                      placeholder="Nhập Phường / Xã"
                      className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-slate-700 mb-1">
                      Tên đường *
                    </label>
                    <input
                      value={popupStreetName}
                      onChange={(e) => setPopupStreetName(e.target.value)}
                      placeholder="Nhập tên đường"
                      className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-slate-700 mb-1">
                      Số nhà
                    </label>
                    <input
                      value={popupHouseNumber}
                      onChange={(e) => setPopupHouseNumber(e.target.value)}
                      placeholder="Nhập số nhà, ngõ, căn hộ..."
                      className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
                    />
                  </div>
                </div>
              </div>
            </div>

            <div className="flex justify-end gap-2 px-5 py-3.5 bg-slate-50 border-t border-slate-100">
              <button
                type="button"
                onClick={() => setMapPopupOpen(false)}
                className="px-4 py-2 rounded-xl border border-slate-300 bg-white text-xs font-medium text-slate-700"
              >
                Đóng
              </button>
              <button
                type="button"
                disabled={locating || !popupProvince.trim() || !popupWard.trim() || !popupStreetName.trim()}
                onClick={handleConfirmPopupLocation}
                className="px-4 py-2 rounded-xl bg-brand-600 text-white text-xs font-semibold hover:bg-brand-700 disabled:opacity-50"
              >
                Xác nhận địa chỉ này
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
