import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Filter, Package, Search, X } from 'lucide-react';
import { Link, useSearchParams } from 'react-router-dom';
import { apiRequest } from '../lib/api';
import type { PageResponse } from '../types/auth';
import type { BrandDto, CategoryDto } from '../types/catalog';
import type { StorefrontProductSummary } from '../types/storefront';

const formatVnd = (amount: number | null) =>
  amount == null ? 'Liên hệ' : new Intl.NumberFormat('vi-VN').format(amount) + ' ₫';

export function ProductsPage() {
  const [searchParams, setSearchParams] = useSearchParams();

  const [brands, setBrands] = useState<BrandDto[]>([]);
  const [categories, setCategories] = useState<CategoryDto[]>([]);
  const [products, setProducts] = useState<StorefrontProductSummary[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);

  const keyword = searchParams.get('keyword') ?? '';
  const category = searchParams.get('category') ?? '';
  const brand = searchParams.get('brand') ?? '';
  const minPrice = searchParams.get('minPrice') ?? '';
  const maxPrice = searchParams.get('maxPrice') ?? '';
  const attr = searchParams.get('attr') ?? '';
  const inStock = searchParams.get('inStock') === 'true';
  const sort = searchParams.get('sort') ?? 'newest';
  const page = Number(searchParams.get('page') ?? '0');

  const [localKeyword, setLocalKeyword] = useState(keyword);
  const [localAttr, setLocalAttr] = useState(attr);
  const [localMinPrice, setLocalMinPrice] = useState(minPrice);
  const [localMaxPrice, setLocalMaxPrice] = useState(maxPrice);

  useEffect(() => {
    setLocalKeyword(keyword);
    setLocalAttr(attr);
    setLocalMinPrice(minPrice);
    setLocalMaxPrice(maxPrice);
  }, [keyword, attr, minPrice, maxPrice]);

  useEffect(() => {
    void Promise.all([
      apiRequest<BrandDto[]>('/api/v1/brands', {}, false).then((r) => setBrands(r.data)),
      apiRequest<CategoryDto[]>('/api/v1/categories', {}, false).then((r) => setCategories(r.data)),
    ]).catch(() => {});
  }, []);

  const fetchProducts = useCallback(async () => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ sort, page: String(page), size: '12' });
      if (keyword) qs.set('keyword', keyword);
      if (category) qs.set('category', category);
      if (brand) qs.set('brand', brand);
      if (minPrice) qs.set('minPrice', minPrice);
      if (maxPrice) qs.set('maxPrice', maxPrice);
      if (attr) qs.set('attr', attr);
      if (inStock) qs.set('inStock', 'true');

      const res = await apiRequest<PageResponse<StorefrontProductSummary>>(
        `/api/v1/products?${qs.toString()}`,
        {},
        false
      );
      setProducts(res.data.items);
      setTotalElements(res.data.totalElements);
      setTotalPages(res.data.totalPages);
    } finally {
      setLoading(false);
    }
  }, [keyword, category, brand, minPrice, maxPrice, attr, inStock, sort, page]);

  useEffect(() => {
    void fetchProducts();
  }, [fetchProducts]);

  const updateParam = (updates: Record<string, string | null>) => {
    const next = new URLSearchParams(searchParams);
    Object.entries(updates).forEach(([k, v]) => {
      if (v === null || v === '') next.delete(k);
      else next.set(k, v);
    });
    if (!('page' in updates)) {
      next.set('page', '0');
    }
    setSearchParams(next);
  };

  const handleApplyFilters = (e: FormEvent) => {
    e.preventDefault();
    updateParam({
      keyword: localKeyword.trim() || null,
      attr: localAttr.trim() || null,
      minPrice: localMinPrice.trim() || null,
      maxPrice: localMaxPrice.trim() || null,
    });
  };

  const resetAll = () => {
    setSearchParams({});
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div className="flex flex-col lg:flex-row gap-8">
        <aside className="w-full lg:w-72 shrink-0 space-y-5">
          <form
            onSubmit={handleApplyFilters}
            className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-5 lg:sticky lg:top-20"
          >
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2 font-semibold text-slate-900">
                <Filter className="h-4 w-4 text-brand-600" />
                Bộ lọc sản phẩm
              </div>
              <button
                type="button"
                onClick={resetAll}
                className="text-xs text-slate-500 hover:text-rose-600 inline-flex items-center gap-1"
              >
                <X className="h-3.5 w-3.5" />
                Xóa lọc
              </button>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1.5">Từ khóa</label>
              <div className="relative">
                <input
                  type="text"
                  value={localKeyword}
                  onChange={(e) => setLocalKeyword(e.target.value)}
                  placeholder="Tên sản phẩm, chip..."
                  className="w-full pl-3 pr-8 py-2 rounded-xl border border-slate-300 text-sm"
                />
                <Search className="h-4 w-4 text-slate-400 absolute right-2.5 top-1/2 -translate-y-1/2" />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1.5">Danh mục</label>
              <select
                value={category}
                onChange={(e) => updateParam({ category: e.target.value || null })}
                className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
              >
                <option value="">Tất cả danh mục</option>
                {categories.map((c) => (
                  <option key={c.id} value={c.slug}>
                    {c.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1.5">Thương hiệu</label>
              <select
                value={brand}
                onChange={(e) => updateParam({ brand: e.target.value || null })}
                className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
              >
                <option value="">Tất cả thương hiệu</option>
                {brands.map((b) => (
                  <option key={b.id} value={b.slug}>
                    {b.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1.5">Khoảng giá (VND)</label>
              <div className="grid grid-cols-2 gap-2">
                <input
                  type="number"
                  min="0"
                  value={localMinPrice}
                  onChange={(e) => setLocalMinPrice(e.target.value)}
                  placeholder="Từ"
                  className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300 text-xs"
                />
                <input
                  type="number"
                  min="0"
                  value={localMaxPrice}
                  onChange={(e) => setLocalMaxPrice(e.target.value)}
                  placeholder="Đến"
                  className="w-full px-2.5 py-1.5 rounded-lg border border-slate-300 text-xs"
                />
              </div>
              <div className="flex flex-wrap gap-1.5 mt-2">
                {[
                  { label: '< 5tr', min: null, max: '5000000' },
                  { label: '5 - 20tr', min: '5000000', max: '20000000' },
                  { label: '> 20tr', min: '20000000', max: null },
                ].map((preset) => (
                  <button
                    key={preset.label}
                    type="button"
                    onClick={() => updateParam({ minPrice: preset.min, maxPrice: preset.max })}
                    className="px-2 py-1 rounded-lg bg-slate-100 hover:bg-slate-200 text-[11px] text-slate-700"
                  >
                    {preset.label}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1.5">
                Thuộc tính (dung lượng, màu...)
              </label>
              <input
                type="text"
                value={localAttr}
                onChange={(e) => setLocalAttr(e.target.value)}
                placeholder="vd. 256GB, Titan, USB-C"
                className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
              />
            </div>

            <label className="flex items-center gap-2 text-sm text-slate-700 cursor-pointer">
              <input
                type="checkbox"
                checked={inStock}
                onChange={(e) => updateParam({ inStock: e.target.checked ? 'true' : null })}
                className="rounded border-slate-300 text-brand-600"
              />
              Chỉ hiển thị sản phẩm còn hàng
            </label>

            <button
              type="submit"
              className="w-full py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700 transition-colors"
            >
              Áp dụng bộ lọc
            </button>
          </form>
        </aside>

        <section className="flex-1 space-y-5">
          <div className="bg-white rounded-2xl border border-slate-200 px-5 py-3.5 flex flex-wrap items-center justify-between gap-3">
            <div className="text-sm text-slate-600">
              Tìm thấy <strong>{totalElements}</strong> sản phẩm
            </div>
            <div className="flex items-center gap-2 text-sm">
              <span className="text-slate-500">Sắp xếp:</span>
              <select
                value={sort}
                onChange={(e) => updateParam({ sort: e.target.value })}
                className="px-3 py-1.5 rounded-xl border border-slate-300 text-sm"
              >
                <option value="newest">Mới nhất</option>
                <option value="price_asc">Giá thấp đến cao</option>
                <option value="price_desc">Giá cao đến thấp</option>
                <option value="name_asc">Tên A - Z</option>
              </select>
            </div>
          </div>

          {loading ? (
            <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center text-sm text-slate-500">
              Đang tải danh sách sản phẩm...
            </div>
          ) : products.length === 0 ? (
            <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center space-y-3">
              <Package className="h-10 w-10 text-slate-300 mx-auto" />
              <div className="font-medium text-slate-700">Không tìm thấy sản phẩm phù hợp</div>
              <button
                onClick={resetAll}
                className="px-4 py-2 rounded-xl bg-slate-900 text-white text-xs font-medium"
              >
                Đặt lại bộ lọc
              </button>
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
              {products.map((p) => (
                <Link
                  key={p.id}
                  to={`/san-pham/${p.slug}`}
                  className="group bg-white rounded-2xl border border-slate-200 overflow-hidden hover:border-brand-500 hover:shadow-md transition-all flex flex-col"
                >
                  <div className="aspect-[4/3] bg-slate-100 flex items-center justify-center overflow-hidden">
                    {p.primaryImageUrl ? (
                      <img
                        src={p.primaryImageUrl}
                        alt={p.name}
                        className="h-full w-full object-cover group-hover:scale-105 transition-transform"
                      />
                    ) : (
                      <Package className="h-12 w-12 text-slate-300" />
                    )}
                  </div>
                  <div className="p-4 flex-1 flex flex-col justify-between space-y-3">
                    <div>
                      <div className="text-[11px] font-semibold uppercase tracking-wide text-brand-600">
                        {p.brandName} • {p.categoryName}
                      </div>
                      <h3 className="font-semibold text-slate-900 mt-1 group-hover:text-brand-700">
                        {p.name}
                      </h3>
                      {p.shortDescription && (
                        <p className="text-xs text-slate-500 mt-1 line-clamp-2">{p.shortDescription}</p>
                      )}
                    </div>
                    <div className="flex items-end justify-between pt-2 border-t border-slate-100">
                      <div>
                        <div className="text-base font-bold text-rose-600">{formatVnd(p.minPrice)}</div>
                        {p.compareAtPrice && p.minPrice && p.compareAtPrice > p.minPrice && (
                          <div className="text-xs text-slate-400 line-through">
                            {formatVnd(p.compareAtPrice)}
                          </div>
                        )}
                      </div>
                      <span
                        className={`text-[11px] font-medium px-2 py-0.5 rounded-full ${
                          p.inStock ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-500'
                        }`}
                      >
                        {p.inStock ? `Còn ${p.totalAvailableStock}` : 'Hết hàng'}
                      </span>
                    </div>
                  </div>
                </Link>
              ))}
            </div>
          )}

          {totalPages > 1 && (
            <div className="flex justify-center gap-2 pt-2">
              {Array.from({ length: totalPages }, (_, idx) => (
                <button
                  key={idx}
                  onClick={() => updateParam({ page: String(idx) })}
                  className={`px-3.5 py-1.5 rounded-xl text-sm font-medium ${
                    idx === page
                      ? 'bg-brand-600 text-white'
                      : 'bg-white border border-slate-200 text-slate-700 hover:bg-slate-50'
                  }`}
                >
                  {idx + 1}
                </button>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
