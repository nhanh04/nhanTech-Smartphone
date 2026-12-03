import { useEffect, useMemo, useState } from 'react';
import { Check, Package, ShoppingCart } from 'lucide-react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { ApiError, apiRequest } from '../lib/api';
import type { StorefrontProductDetail, StorefrontVariant } from '../types/storefront';

const formatVnd = (amount: number) => new Intl.NumberFormat('vi-VN').format(amount) + ' ₫';

function parseJsonPairs(text: string | null): Array<[string, string]> {
  if (!text) return [];
  try {
    const parsed = JSON.parse(text) as Record<string, unknown>;
    return Object.entries(parsed).map(([k, v]) => [k, String(v)]);
  } catch {
    return [];
  }
}

export function ProductDetailPage() {
  const { slug } = useParams<{ slug: string }>();
  const { user, isAuthenticated } = useAuth();
  const isAdminAccount = user?.roles.includes('ADMIN') ?? false;
  const { addToCart } = useCart();
  const navigate = useNavigate();
  const location = useLocation();

  const [product, setProduct] = useState<StorefrontProductDetail | null>(null);
  const [selectedVariant, setSelectedVariant] = useState<StorefrontVariant | null>(null);
  const [activeImage, setActiveImage] = useState<string | null>(null);
  const [quantity, setQuantity] = useState(1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [adding, setAdding] = useState(false);

  useEffect(() => {
    if (!slug) return;
    setLoading(true);
    setError(null);
    apiRequest<StorefrontProductDetail>(`/api/v1/products/slug/${encodeURIComponent(slug)}`, {}, false)
      .then((res) => {
        setProduct(res.data);
        const firstInStock = res.data.variants.find((v) => v.inStock) ?? res.data.variants[0] ?? null;
        setSelectedVariant(firstInStock);
        setActiveImage(res.data.images[0]?.imageUrl ?? null);
        setQuantity(1);
      })
      .catch((err) => {
        setError(err instanceof ApiError ? err.message : 'Không tìm thấy sản phẩm');
      })
      .finally(() => setLoading(false));
  }, [slug]);

  const specPairs = useMemo(() => parseJsonPairs(product?.specsText ?? null), [product?.specsText]);
  const variantAttrPairs = useMemo(
    () => parseJsonPairs(selectedVariant?.attributesText ?? null),
    [selectedVariant?.attributesText]
  );

  const handleAddToCart = async () => {
    if (!selectedVariant) return;
    if (!isAuthenticated) {
      navigate('/dang-nhap', { state: { from: location.pathname } });
      return;
    }
    setAdding(true);
    setFeedback(null);
    try {
      await addToCart(selectedVariant.id, quantity);
      setFeedback({ type: 'ok', text: `Đã thêm ${quantity} x "${selectedVariant.name}" vào giỏ hàng` });
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Không thể thêm vào giỏ' });
    } finally {
      setAdding(false);
    }
  };

  if (loading) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-16 text-center text-sm text-slate-500">
        Đang tải chi tiết sản phẩm...
      </div>
    );
  }

  if (error || !product) {
    return (
      <div className="max-w-lg mx-auto my-16 bg-white p-8 rounded-2xl border border-slate-200 text-center space-y-4">
        <h2 className="text-lg font-bold text-slate-900">{error ?? 'Sản phẩm không khả dụng'}</h2>
        <Link
          to="/san-pham"
          className="inline-block px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-medium"
        >
          Quay lại danh sách sản phẩm
        </Link>
      </div>
    );
  }

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      <nav className="text-xs text-slate-500 flex flex-wrap items-center gap-1.5">
        <Link to="/" className="hover:text-brand-600">Trang chủ</Link>
        <span>/</span>
        <Link to={`/san-pham?category=${encodeURIComponent(product.categorySlug)}`} className="hover:text-brand-600">
          {product.categoryName}
        </Link>
        <span>/</span>
        <span className="text-slate-800 font-medium">{product.name}</span>
      </nav>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 bg-white rounded-3xl border border-slate-200 p-6 md:p-8 shadow-sm">
        <div className="lg:col-span-5 space-y-3">
          <div className="aspect-square rounded-2xl bg-slate-100 border border-slate-200 overflow-hidden flex items-center justify-center">
            {activeImage ? (
              <img src={activeImage} alt={product.name} className="h-full w-full object-cover" />
            ) : (
              <Package className="h-20 w-20 text-slate-300" />
            )}
          </div>
          {product.images.length > 1 && (
            <div className="flex gap-2 overflow-x-auto pb-1">
              {product.images.map((img) => (
                <button
                  key={img.id}
                  type="button"
                  onClick={() => setActiveImage(img.imageUrl)}
                  className={`h-16 w-16 rounded-xl overflow-hidden border-2 shrink-0 ${
                    activeImage === img.imageUrl ? 'border-brand-600' : 'border-slate-200'
                  }`}
                >
                  <img src={img.imageUrl} alt={img.altText ?? product.name} className="h-full w-full object-cover" />
                </button>
              ))}
            </div>
          )}
        </div>

        <div className="lg:col-span-7 space-y-6">
          <div>
            <div className="text-xs font-semibold uppercase tracking-wide text-brand-600">
              {product.brandName} • {product.categoryName}
            </div>
            <h1 className="text-2xl md:text-3xl font-bold text-slate-900 mt-1">{product.name}</h1>
            {product.shortDescription && (
              <p className="text-sm text-slate-600 mt-2">{product.shortDescription}</p>
            )}
          </div>

          {selectedVariant && (
            <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 flex flex-wrap items-baseline justify-between gap-3">
              <div>
                <div className="text-2xl font-bold text-rose-600">{formatVnd(selectedVariant.price)}</div>
                {selectedVariant.compareAtPrice && selectedVariant.compareAtPrice > selectedVariant.price && (
                  <div className="text-sm text-slate-400 line-through">
                    {formatVnd(selectedVariant.compareAtPrice)}
                  </div>
                )}
              </div>
              <div className="text-right">
                <div className="text-xs font-mono text-slate-500">SKU: {selectedVariant.sku}</div>
                <span
                  className={`inline-block mt-1 px-2.5 py-0.5 rounded-full text-xs font-semibold ${
                    selectedVariant.inStock
                      ? 'bg-emerald-50 text-emerald-700'
                      : 'bg-rose-50 text-rose-700'
                  }`}
                >
                  {selectedVariant.inStock
                    ? `Còn ${selectedVariant.availableQuantity} sản phẩm`
                    : 'Tạm hết hàng'}
                </span>
              </div>
            </div>
          )}

          <div className="space-y-2">
            <div className="text-sm font-semibold text-slate-900">Chọn phiên bản / biến thể</div>
            {product.variants.length === 0 ? (
              <div className="text-sm text-slate-500">Sản phẩm hiện chưa có phiên bản đang bán.</div>
            ) : (
              <div className="flex flex-wrap gap-2.5">
                {product.variants.map((v) => {
                  const isSelected = selectedVariant?.id === v.id;
                  return (
                    <button
                      key={v.id}
                      type="button"
                      onClick={() => {
                        setSelectedVariant(v);
                        setQuantity(1);
                        setFeedback(null);
                      }}
                      className={`px-4 py-2.5 rounded-xl border text-left transition-all ${
                        isSelected
                          ? 'border-brand-600 bg-brand-50 text-brand-900 ring-1 ring-brand-600'
                          : 'border-slate-200 bg-white hover:border-slate-300'
                      }`}
                    >
                      <div className="text-sm font-semibold flex items-center gap-1.5">
                        {isSelected && <Check className="h-3.5 w-3.5 text-brand-600" />}
                        {v.name}
                      </div>
                      <div className="text-xs text-slate-500 mt-0.5">
                        {formatVnd(v.price)} • {v.inStock ? `Còn ${v.availableQuantity}` : 'Hết hàng'}
                      </div>
                    </button>
                  );
                })}
              </div>
            )}
          </div>

          {variantAttrPairs.length > 0 && (
            <div className="flex flex-wrap gap-2 text-xs">
              {variantAttrPairs.map(([k, v]) => (
                <span key={k} className="px-2.5 py-1 rounded-lg bg-slate-100 text-slate-700">
                  {k}: <strong>{v}</strong>
                </span>
              ))}
            </div>
          )}

          {selectedVariant && (
            isAdminAccount ? (
              <div className="p-3.5 rounded-xl bg-slate-100 border border-slate-200 text-xs text-slate-600">
                Tài khoản Quản trị viên (ADMIN) chỉ dùng cho nghiệp vụ quản trị, không đặt hàng.
              </div>
            ) : (
            <div className="flex flex-wrap items-center gap-4 pt-2">
              <div className="flex items-center border border-slate-300 rounded-xl overflow-hidden">
                <button
                  type="button"
                  onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                  className="px-3.5 py-2 text-slate-700 hover:bg-slate-100"
                >
                  −
                </button>
                <span className="px-4 py-2 text-sm font-semibold min-w-[44px] text-center">
                  {quantity}
                </span>
                <button
                  type="button"
                  onClick={() =>
                    setQuantity((q) => Math.min(Math.max(1, selectedVariant.availableQuantity), q + 1))
                  }
                  className="px-3.5 py-2 text-slate-700 hover:bg-slate-100"
                >
                  +
                </button>
              </div>

              <button
                type="button"
                disabled={!selectedVariant.inStock || adding}
                onClick={() => void handleAddToCart()}
                className="flex-1 min-w-[220px] inline-flex items-center justify-center gap-2 px-6 py-3 rounded-xl bg-brand-600 text-white font-semibold text-sm hover:bg-brand-700 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
              >
                <ShoppingCart className="h-4 w-4" />
                {!selectedVariant.inStock
                  ? 'Tạm hết hàng'
                  : adding
                  ? 'Đang thêm...'
                  : isAuthenticated
                  ? 'Thêm vào giỏ hàng'
                  : 'Đăng nhập để thêm vào giỏ'}
              </button>
            </div>
            )
          )}

          {feedback && (
            <div
              className={`p-3.5 rounded-xl border text-sm flex items-center justify-between gap-3 ${
                feedback.type === 'ok'
                  ? 'bg-emerald-50 border-emerald-200 text-emerald-700'
                  : 'bg-rose-50 border-rose-200 text-rose-700'
              }`}
            >
              <span>{feedback.text}</span>
              {feedback.type === 'ok' && (
                <Link to="/gio-hang" className="font-semibold underline shrink-0">
                  Xem giỏ hàng →
                </Link>
              )}
            </div>
          )}
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-7 bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-3">
          <h2 className="text-lg font-bold text-slate-900">Mô tả sản phẩm</h2>
          <p className="text-sm text-slate-700 whitespace-pre-line leading-relaxed">
            {product.description || product.shortDescription || 'Đang cập nhật mô tả chi tiết.'}
          </p>
        </div>

        <div className="lg:col-span-5 bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-3">
          <h2 className="text-lg font-bold text-slate-900">Thông số kỹ thuật</h2>
          {specPairs.length > 0 ? (
            <dl className="divide-y divide-slate-100 text-sm">
              {specPairs.map(([k, v]) => (
                <div key={k} className="py-2.5 flex justify-between gap-4">
                  <dt className="text-slate-500">{k}</dt>
                  <dd className="font-medium text-slate-900 text-right">{v}</dd>
                </div>
              ))}
            </dl>
          ) : (
            <p className="text-sm text-slate-500">{product.specsText || 'Chưa có thông số chi tiết.'}</p>
          )}
        </div>
      </div>
    </div>
  );
}
