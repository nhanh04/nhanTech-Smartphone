import { useCallback, useEffect, useState, type ChangeEvent, type FormEvent } from 'react';
import { ImagePlus, Package, Plus, RefreshCw, Star, Trash2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ApiError, apiRequest, apiUpload } from '../lib/api';
import type { PageResponse } from '../types/auth';
import type {
  BrandDto,
  CategoryDto,
  ProductDetailDto,
  ProductStatus,
  ProductSummaryDto,
} from '../types/catalog';

const formatVnd = (amount: number | null) =>
  amount == null ? '—' : new Intl.NumberFormat('vi-VN').format(amount) + ' ₫';

export function AdminCatalogPage() {
  const { hasRole } = useAuth();
  const canWrite = hasRole('ADMIN') || hasRole('STAFF');

  const [tab, setTab] = useState<'products' | 'brands' | 'categories'>('products');
  const [brands, setBrands] = useState<BrandDto[]>([]);
  const [categories, setCategories] = useState<CategoryDto[]>([]);
  const [products, setProducts] = useState<ProductSummaryDto[]>([]);
  const [selectedProduct, setSelectedProduct] = useState<ProductDetailDto | null>(null);

  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [loading, setLoading] = useState(false);

  // Form states
  const [brandName, setBrandName] = useState('');
  const [brandDesc, setBrandDesc] = useState('');
  const [catName, setCatName] = useState('');
  const [catDesc, setCatDesc] = useState('');

  const [showNewProduct, setShowNewProduct] = useState(false);
  const [prodName, setProdName] = useState('');
  const [prodBrandId, setProdBrandId] = useState('');
  const [prodCatId, setProdCatId] = useState('');
  const [prodShortDesc, setProdShortDesc] = useState('');
  const [prodSpecs, setProdSpecs] = useState('');
  const [prodStatus, setProdStatus] = useState<ProductStatus>('PUBLISHED');

  const [varSku, setVarSku] = useState('');
  const [varName, setVarName] = useState('');
  const [varPrice, setVarPrice] = useState('');
  const [varComparePrice, setVarComparePrice] = useState('');
  const [varAttrs, setVarAttrs] = useState('');

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const params = new URLSearchParams({ size: '50' });
      if (keyword.trim()) params.set('keyword', keyword.trim());
      if (statusFilter) params.set('status', statusFilter);

      const [bRes, cRes, pRes] = await Promise.all([
        apiRequest<BrandDto[]>('/api/v1/admin/brands'),
        apiRequest<CategoryDto[]>('/api/v1/admin/categories'),
        apiRequest<PageResponse<ProductSummaryDto>>(`/api/v1/admin/products?${params.toString()}`),
      ]);
      setBrands(bRes.data);
      setCategories(cRes.data);
      setProducts(pRes.data.items);
      if (!prodBrandId && bRes.data[0]) setProdBrandId(String(bRes.data[0].id));
      if (!prodCatId && cRes.data[0]) setProdCatId(String(cRes.data[0].id));
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Lỗi tải danh mục' });
    } finally {
      setLoading(false);
    }
  }, [keyword, statusFilter, prodBrandId, prodCatId]);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const loadProductDetail = async (id: number) => {
    try {
      const res = await apiRequest<ProductDetailDto>(`/api/v1/admin/products/${id}`);
      setSelectedProduct(res.data);
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Không tải được chi tiết' });
    }
  };

  const handleCreateBrand = async (e: FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    try {
      await apiRequest<BrandDto>('/api/v1/admin/brands', {
        method: 'POST',
        body: JSON.stringify({ name: brandName, description: brandDesc || null, active: true }),
      });
      setBrandName('');
      setBrandDesc('');
      setFeedback({ type: 'ok', text: 'Đã tạo thương hiệu mới' });
      await loadAll();
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Tạo thương hiệu thất bại' });
    }
  };

  const handleCreateCategory = async (e: FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    try {
      await apiRequest<CategoryDto>('/api/v1/admin/categories', {
        method: 'POST',
        body: JSON.stringify({ name: catName, description: catDesc || null, active: true }),
      });
      setCatName('');
      setCatDesc('');
      setFeedback({ type: 'ok', text: 'Đã tạo danh mục mới' });
      await loadAll();
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Tạo danh mục thất bại' });
    }
  };

  const handleCreateProduct = async (e: FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    try {
      const res = await apiRequest<ProductDetailDto>('/api/v1/admin/products', {
        method: 'POST',
        body: JSON.stringify({
          brandId: Number(prodBrandId),
          categoryId: Number(prodCatId),
          name: prodName,
          shortDescription: prodShortDesc || null,
          description: prodShortDesc || null,
          specsText: prodSpecs || null,
          status: prodStatus,
        }),
      });
      setProdName('');
      setProdShortDesc('');
      setProdSpecs('');
      setShowNewProduct(false);
      setSelectedProduct(res.data);
      setFeedback({ type: 'ok', text: `Đã tạo sản phẩm "${res.data.name}"` });
      await loadAll();
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Tạo sản phẩm thất bại' });
    }
  };

  const handleChangeProductStatus = async (productId: number, status: ProductStatus) => {
    try {
      const res = await apiRequest<ProductDetailDto>(`/api/v1/admin/products/${productId}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setSelectedProduct(res.data);
      setFeedback({ type: 'ok', text: `Đã đổi trạng thái sang ${status}` });
      await loadAll();
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Lỗi đổi trạng thái' });
    }
  };

  const handleCreateVariant = async (e: FormEvent) => {
    e.preventDefault();
    if (!selectedProduct) return;
    setFeedback(null);
    try {
      await apiRequest(`/api/v1/admin/products/${selectedProduct.id}/variants`, {
        method: 'POST',
        body: JSON.stringify({
          sku: varSku,
          name: varName,
          attributesText: varAttrs || null,
          price: Number(varPrice),
          compareAtPrice: varComparePrice ? Number(varComparePrice) : null,
        }),
      });
      setVarSku('');
      setVarName('');
      setVarPrice('');
      setVarComparePrice('');
      setVarAttrs('');
      setFeedback({ type: 'ok', text: 'Đã thêm biến thể mới và khởi tạo bản ghi tồn kho' });
      await Promise.all([loadProductDetail(selectedProduct.id), loadAll()]);
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Thêm biến thể thất bại' });
    }
  };

  const handleDiscontinueVariant = async (variantId: number) => {
    if (!selectedProduct) return;
    try {
      await apiRequest(`/api/v1/admin/variants/${variantId}/discontinue`, { method: 'PATCH' });
      setFeedback({ type: 'ok', text: 'Đã chuyển biến thể sang trạng thái ngừng bán' });
      await loadProductDetail(selectedProduct.id);
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Thao tác thất bại' });
    }
  };

  const handleUploadImage = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !selectedProduct) return;
    const formData = new FormData();
    formData.append('file', file);
    formData.append('primary', String(selectedProduct.images.length === 0));
    try {
      await apiUpload(`/api/v1/admin/products/${selectedProduct.id}/images/upload`, formData);
      setFeedback({ type: 'ok', text: 'Đã tải lên hình ảnh sản phẩm' });
      await Promise.all([loadProductDetail(selectedProduct.id), loadAll()]);
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Tải ảnh thất bại' });
    } finally {
      e.target.value = '';
    }
  };

  const handleSetPrimaryImage = async (imageId: number) => {
    if (!selectedProduct) return;
    try {
      await apiRequest(`/api/v1/admin/products/${selectedProduct.id}/images/${imageId}/primary`, {
        method: 'PATCH',
      });
      await Promise.all([loadProductDetail(selectedProduct.id), loadAll()]);
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Không thể đặt ảnh chính' });
    }
  };

  const handleDeleteImage = async (imageId: number) => {
    if (!selectedProduct) return;
    try {
      await apiRequest(`/api/v1/admin/products/${selectedProduct.id}/images/${imageId}`, {
        method: 'DELETE',
      });
      await Promise.all([loadProductDetail(selectedProduct.id), loadAll()]);
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof ApiError ? err.message : 'Không thể xóa ảnh' });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex gap-2">
          {[
            { id: 'products', label: `Sản phẩm (${products.length})` },
            { id: 'brands', label: `Thương hiệu (${brands.length})` },
            { id: 'categories', label: `Danh mục (${categories.length})` },
          ].map((item) => (
            <button
              key={item.id}
              onClick={() => setTab(item.id as typeof tab)}
              className={`px-4 py-2 rounded-xl text-sm font-medium ${
                tab === item.id
                  ? 'bg-brand-600 text-white'
                  : 'bg-white text-slate-700 border border-slate-200'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>
        <button
          onClick={() => void loadAll()}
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

      {tab === 'products' && (
        <div className="space-y-6">
          <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex flex-wrap gap-2">
                <input
                  type="text"
                  value={keyword}
                  onChange={(e) => setKeyword(e.target.value)}
                  placeholder="Tìm tên sản phẩm hoặc slug..."
                  className="px-3.5 py-2 rounded-xl border border-slate-300 text-sm w-60"
                />
                <select
                  value={statusFilter}
                  onChange={(e) => setStatusFilter(e.target.value)}
                  className="px-3 py-2 rounded-xl border border-slate-300 text-sm"
                >
                  <option value="">Tất cả trạng thái</option>
                  <option value="PUBLISHED">PUBLISHED (Công khai)</option>
                  <option value="DRAFT">DRAFT (Nháp)</option>
                  <option value="DISCONTINUED">DISCONTINUED (Ngừng bán)</option>
                </select>
              </div>
              {canWrite && (
                <button
                  onClick={() => setShowNewProduct((v) => !v)}
                  className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-medium hover:bg-brand-700"
                >
                  <Plus className="h-4 w-4" />
                  Thêm sản phẩm
                </button>
              )}
            </div>

            {showNewProduct && canWrite && (
              <form
                onSubmit={handleCreateProduct}
                className="grid grid-cols-1 md:grid-cols-3 gap-3 p-4 rounded-xl bg-slate-50 border border-slate-200"
              >
                <input
                  required
                  value={prodName}
                  onChange={(e) => setProdName(e.target.value)}
                  placeholder="Tên sản phẩm *"
                  className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
                />
                <select
                  value={prodBrandId}
                  onChange={(e) => setProdBrandId(e.target.value)}
                  className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
                >
                  {brands.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.name}
                    </option>
                  ))}
                </select>
                <select
                  value={prodCatId}
                  onChange={(e) => setProdCatId(e.target.value)}
                  className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
                >
                  {categories.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>
                <input
                  value={prodShortDesc}
                  onChange={(e) => setProdShortDesc(e.target.value)}
                  placeholder="Mô tả ngắn"
                  className="md:col-span-2 px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
                />
                <select
                  value={prodStatus}
                  onChange={(e) => setProdStatus(e.target.value as ProductStatus)}
                  className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
                >
                  <option value="PUBLISHED">PUBLISHED</option>
                  <option value="DRAFT">DRAFT</option>
                </select>
                <input
                  value={prodSpecs}
                  onChange={(e) => setProdSpecs(e.target.value)}
                  placeholder='Thông số JSON (vd. {"Chip":"A18 Pro"})'
                  className="md:col-span-2 px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
                />
                <button
                  type="submit"
                  className="px-4 py-2 rounded-lg bg-slate-900 text-white text-sm font-medium"
                >
                  Lưu sản phẩm
                </button>
              </form>
            )}

            <div className="overflow-x-auto">
              <table className="w-full text-sm text-left">
                <thead className="bg-slate-50 text-slate-600 border-b border-slate-200">
                  <tr>
                    <th className="py-2.5 px-3">Sản phẩm</th>
                    <th className="py-2.5 px-3">Thương hiệu</th>
                    <th className="py-2.5 px-3">Danh mục</th>
                    <th className="py-2.5 px-3">Giá từ</th>
                    <th className="py-2.5 px-3">Biến thể</th>
                    <th className="py-2.5 px-3">Trạng thái</th>
                    <th className="py-2.5 px-3 text-right">Chi tiết</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {products.map((p) => (
                    <tr
                      key={p.id}
                      className={selectedProduct?.id === p.id ? 'bg-blue-50/50' : 'hover:bg-slate-50'}
                    >
                      <td className="py-2.5 px-3 font-medium flex items-center gap-2.5">
                        {p.primaryImageUrl ? (
                          <img
                            src={p.primaryImageUrl}
                            alt={p.name}
                            className="h-9 w-9 rounded-lg object-cover border border-slate-200"
                          />
                        ) : (
                          <span className="h-9 w-9 rounded-lg bg-slate-100 flex items-center justify-center text-slate-400">
                            <Package className="h-4 w-4" />
                          </span>
                        )}
                        <div>
                          <div>{p.name}</div>
                          <div className="text-xs text-slate-400">{p.slug}</div>
                        </div>
                      </td>
                      <td className="py-2.5 px-3">{p.brandName}</td>
                      <td className="py-2.5 px-3">{p.categoryName}</td>
                      <td className="py-2.5 px-3 font-medium">{formatVnd(p.minPrice)}</td>
                      <td className="py-2.5 px-3">{p.variantCount}</td>
                      <td className="py-2.5 px-3">
                        <span
                          className={`px-2 py-0.5 rounded-full text-xs font-medium ${
                            p.status === 'PUBLISHED'
                              ? 'bg-emerald-50 text-emerald-700'
                              : p.status === 'DRAFT'
                              ? 'bg-amber-50 text-amber-700'
                              : 'bg-rose-50 text-rose-700'
                          }`}
                        >
                          {p.status}
                        </span>
                      </td>
                      <td className="py-2.5 px-3 text-right">
                        <button
                          onClick={() => void loadProductDetail(p.id)}
                          className="px-3 py-1 rounded-lg border border-slate-300 text-xs font-medium hover:bg-white"
                        >
                          Biến thể & Ảnh
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {selectedProduct && (
            <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-6">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-4">
                <div>
                  <h2 className="text-lg font-bold text-slate-900">{selectedProduct.name}</h2>
                  <p className="text-xs text-slate-500">
                    {selectedProduct.brandName} • {selectedProduct.categoryName} • slug: {selectedProduct.slug}
                  </p>
                </div>
                {canWrite && (
                  <div className="flex items-center gap-2">
                    <span className="text-xs text-slate-500">Trạng thái:</span>
                    {(['PUBLISHED', 'DRAFT', 'DISCONTINUED'] as ProductStatus[]).map((st) => (
                      <button
                        key={st}
                        onClick={() => void handleChangeProductStatus(selectedProduct.id, st)}
                        className={`px-2.5 py-1 rounded-lg text-xs font-medium border ${
                          selectedProduct.status === st
                            ? 'bg-slate-900 text-white border-slate-900'
                            : 'bg-white text-slate-700 border-slate-200'
                        }`}
                      >
                        {st}
                      </button>
                    ))}
                  </div>
                )}
              </div>

              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <div className="space-y-3">
                  <h3 className="text-sm font-semibold text-slate-900">
                    Biến thể & SKU ({selectedProduct.variants.length})
                  </h3>
                  <div className="space-y-2">
                    {selectedProduct.variants.map((v) => (
                      <div
                        key={v.id}
                        className="p-3 rounded-xl border border-slate-200 flex items-center justify-between gap-3 text-sm"
                      >
                        <div>
                          <div className="font-medium">
                            {v.name}{' '}
                            <span className="font-mono text-xs text-slate-500">({v.sku})</span>
                          </div>
                          <div className="text-xs text-slate-600">
                            Giá: <strong>{formatVnd(v.price)}</strong> • Trạng thái:{' '}
                            <span className={v.status === 'ACTIVE' ? 'text-emerald-700' : 'text-rose-600'}>
                              {v.status}
                            </span>
                          </div>
                        </div>
                        {canWrite && v.status === 'ACTIVE' && (
                          <button
                            onClick={() => void handleDiscontinueVariant(v.id)}
                            className="px-2.5 py-1 rounded-lg border border-rose-200 text-rose-600 text-xs hover:bg-rose-50"
                          >
                            Ngừng bán
                          </button>
                        )}
                      </div>
                    ))}
                  </div>

                  {canWrite && (
                    <form onSubmit={handleCreateVariant} className="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-2">
                      <div className="text-xs font-semibold text-slate-700">Thêm biến thể mới</div>
                      <div className="grid grid-cols-2 gap-2">
                        <input
                          required
                          value={varSku}
                          onChange={(e) => setVarSku(e.target.value)}
                          placeholder="Mã SKU duy nhất *"
                          className="px-2.5 py-1.5 rounded-lg border border-slate-300 text-xs bg-white"
                        />
                        <input
                          required
                          value={varName}
                          onChange={(e) => setVarName(e.target.value)}
                          placeholder="Tên biến thể *"
                          className="px-2.5 py-1.5 rounded-lg border border-slate-300 text-xs bg-white"
                        />
                        <input
                          required
                          type="number"
                          min="1000"
                          value={varPrice}
                          onChange={(e) => setVarPrice(e.target.value)}
                          placeholder="Giá bán (VND) *"
                          className="px-2.5 py-1.5 rounded-lg border border-slate-300 text-xs bg-white"
                        />
                        <input
                          type="number"
                          min="1000"
                          value={varComparePrice}
                          onChange={(e) => setVarComparePrice(e.target.value)}
                          placeholder="Giá niêm yết"
                          className="px-2.5 py-1.5 rounded-lg border border-slate-300 text-xs bg-white"
                        />
                      </div>
                      <div className="flex gap-2">
                        <input
                          value={varAttrs}
                          onChange={(e) => setVarAttrs(e.target.value)}
                          placeholder='Thuộc tính (vd. {"Màu":"Đen"})'
                          className="flex-1 px-2.5 py-1.5 rounded-lg border border-slate-300 text-xs bg-white"
                        />
                        <button
                          type="submit"
                          className="px-3 py-1.5 rounded-lg bg-brand-600 text-white text-xs font-medium"
                        >
                          Thêm SKU
                        </button>
                      </div>
                    </form>
                  )}
                </div>

                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <h3 className="text-sm font-semibold text-slate-900">
                      Hình ảnh sản phẩm ({selectedProduct.images.length})
                    </h3>
                    {canWrite && (
                      <label className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-900 text-white text-xs font-medium cursor-pointer hover:bg-slate-800">
                        <ImagePlus className="h-3.5 w-3.5" />
                        Upload ảnh
                        <input
                          type="file"
                          accept="image/png,image/jpeg,image/webp"
                          onChange={(e) => void handleUploadImage(e)}
                          className="hidden"
                        />
                      </label>
                    )}
                  </div>

                  {selectedProduct.images.length === 0 ? (
                    <div className="p-6 rounded-xl border border-dashed border-slate-300 text-center text-xs text-slate-500">
                      Chưa có hình ảnh nào. Nhấn "Upload ảnh" (PNG/JPG/WEBP) để tải lên.
                    </div>
                  ) : (
                    <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                      {selectedProduct.images.map((img) => (
                        <div
                          key={img.id}
                          className="relative rounded-xl border border-slate-200 overflow-hidden bg-slate-50"
                        >
                          <img
                            src={img.imageUrl}
                            alt={img.altText ?? selectedProduct.name}
                            className="h-28 w-full object-cover"
                          />
                          <div className="p-2 flex items-center justify-between bg-white text-xs">
                            <button
                              onClick={() => canWrite && void handleSetPrimaryImage(img.id)}
                              className={`inline-flex items-center gap-1 ${
                                img.primary ? 'text-amber-600 font-semibold' : 'text-slate-500'
                              }`}
                            >
                              <Star className="h-3.5 w-3.5" />
                              {img.primary ? 'Ảnh chính' : 'Đặt chính'}
                            </button>
                            {canWrite && (
                              <button
                                onClick={() => void handleDeleteImage(img.id)}
                                className="text-rose-500 hover:text-rose-700"
                              >
                                <Trash2 className="h-3.5 w-3.5" />
                              </button>
                            )}
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            </div>
          )}
        </div>
      )}

      {tab === 'brands' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {canWrite && (
            <form onSubmit={handleCreateBrand} className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-3 h-fit">
              <h2 className="font-semibold text-slate-900">Thêm thương hiệu</h2>
              <input
                required
                value={brandName}
                onChange={(e) => setBrandName(e.target.value)}
                placeholder="Tên thương hiệu *"
                className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
              />
              <input
                value={brandDesc}
                onChange={(e) => setBrandDesc(e.target.value)}
                placeholder="Mô tả ngắn"
                className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
              />
              <button
                type="submit"
                className="w-full py-2 rounded-xl bg-brand-600 text-white text-sm font-medium"
              >
                Tạo thương hiệu
              </button>
            </form>
          )}
          <div className="lg:col-span-2 bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-slate-600 border-b border-slate-200">
                <tr>
                  <th className="py-2 px-3">Tên</th>
                  <th className="py-2 px-3">Slug</th>
                  <th className="py-2 px-3">Mô tả</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {brands.map((b) => (
                  <tr key={b.id}>
                    <td className="py-2 px-3 font-medium">{b.name}</td>
                    <td className="py-2 px-3 font-mono text-xs text-slate-500">{b.slug}</td>
                    <td className="py-2 px-3 text-slate-600">{b.description ?? '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'categories' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {canWrite && (
            <form onSubmit={handleCreateCategory} className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-3 h-fit">
              <h2 className="font-semibold text-slate-900">Thêm danh mục</h2>
              <input
                required
                value={catName}
                onChange={(e) => setCatName(e.target.value)}
                placeholder="Tên danh mục *"
                className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
              />
              <input
                value={catDesc}
                onChange={(e) => setCatDesc(e.target.value)}
                placeholder="Mô tả ngắn"
                className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
              />
              <button
                type="submit"
                className="w-full py-2 rounded-xl bg-brand-600 text-white text-sm font-medium"
              >
                Tạo danh mục
              </button>
            </form>
          )}
          <div className="lg:col-span-2 bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-slate-600 border-b border-slate-200">
                <tr>
                  <th className="py-2 px-3">Tên</th>
                  <th className="py-2 px-3">Slug</th>
                  <th className="py-2 px-3">Mô tả</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {categories.map((c) => (
                  <tr key={c.id}>
                    <td className="py-2 px-3 font-medium">{c.name}</td>
                    <td className="py-2 px-3 font-mono text-xs text-slate-500">{c.slug}</td>
                    <td className="py-2 px-3 text-slate-600">{c.description ?? '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
