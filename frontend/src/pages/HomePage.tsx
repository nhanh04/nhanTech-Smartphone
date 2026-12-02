import { useEffect, useState } from 'react';
import { ArrowRight, Package, ShieldCheck, Smartphone, Truck } from 'lucide-react';
import { Link } from 'react-router-dom';
import { apiRequest } from '../lib/api';
import type { PageResponse } from '../types/auth';
import type { CategoryDto } from '../types/catalog';
import type { StorefrontProductSummary } from '../types/storefront';

const formatVnd = (amount: number | null) =>
  amount == null ? 'Liên hệ' : new Intl.NumberFormat('vi-VN').format(amount) + ' ₫';

export function HomePage() {
  const [categories, setCategories] = useState<CategoryDto[]>([]);
  const [featured, setFeatured] = useState<StorefrontProductSummary[]>([]);

  useEffect(() => {
    void Promise.all([
      apiRequest<CategoryDto[]>('/api/v1/categories', {}, false).then((r) => setCategories(r.data)),
      apiRequest<PageResponse<StorefrontProductSummary>>('/api/v1/products?size=8', {}, false).then((r) =>
        setFeatured(r.data.items)
      ),
    ]).catch(() => {
      // Bỏ qua lỗi mạng trang chủ khi backend chưa chạy
    });
  }, []);

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 space-y-12">
      <section className="rounded-3xl bg-gradient-to-br from-slate-900 via-brand-900 to-brand-700 text-white p-8 md:p-12 shadow-lg">
        <div className="max-w-3xl space-y-5">
          <span className="inline-flex items-center gap-2 px-3 py-1 rounded-full text-xs font-semibold bg-white/15 text-blue-100">
            <Smartphone className="h-3.5 w-3.5" />
            nhanTech — SmartTech AI Store
          </span>
          <h1 className="text-3xl md:text-4xl font-bold tracking-tight">
            Điện thoại & Phụ kiện Công nghệ Chính hãng
          </h1>
          <p className="text-blue-100 text-base md:text-lg leading-relaxed">
            Khám phá iPhone, Samsung Galaxy, Xiaomi, iPad và phụ kiện cao cấp với tồn kho cập nhật
            trực tiếp, thông số minh bạch và trải nghiệm mua sắm mượt mà.
          </p>
          <div className="flex flex-wrap gap-3 pt-2">
            <Link
              to="/san-pham"
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-white text-slate-900 font-semibold text-sm hover:bg-blue-50 transition-colors"
            >
              Khám phá tất cả sản phẩm
              <ArrowRight className="h-4 w-4" />
            </Link>
            <Link
              to="/gio-hang"
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-white/15 text-white font-semibold text-sm hover:bg-white/25 transition-colors"
            >
              Xem giỏ hàng
            </Link>
          </div>
        </div>
      </section>

      {categories.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-xl font-bold text-slate-900">Danh mục nổi bật</h2>
            <Link to="/san-pham" className="text-sm text-brand-600 font-medium hover:underline">
              Xem tất cả →
            </Link>
          </div>
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            {categories.map((cat) => (
              <Link
                key={cat.id}
                to={`/san-pham?category=${encodeURIComponent(cat.slug)}`}
                className="bg-white p-5 rounded-2xl border border-slate-200 hover:border-brand-500 hover:shadow-md transition-all space-y-1"
              >
                <div className="font-semibold text-slate-900">{cat.name}</div>
                <div className="text-xs text-slate-500 line-clamp-1">{cat.description ?? 'Xem sản phẩm'}</div>
              </Link>
            ))}
          </div>
        </section>
      )}

      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-bold text-slate-900">Sản phẩm mới nhất</h2>
          <Link to="/san-pham" className="text-sm text-brand-600 font-medium hover:underline">
            Lọc & tìm kiếm →
          </Link>
        </div>

        {featured.length === 0 ? (
          <div className="bg-white rounded-2xl border border-slate-200 p-8 text-center text-sm text-slate-500">
            Chưa có sản phẩm công khai hoặc đang kết nối máy chủ.
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {featured.map((p) => (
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
                    <h3 className="font-semibold text-slate-900 mt-1 line-clamp-2 group-hover:text-brand-700">
                      {p.name}
                    </h3>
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
      </section>

      <section className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-white p-6 rounded-2xl border border-slate-200 flex items-start gap-3.5">
          <ShieldCheck className="h-6 w-6 text-brand-600 shrink-0 mt-0.5" />
          <div>
            <h3 className="font-semibold text-slate-900 text-sm">Bảo hành trực tiếp chính hãng</h3>
            <p className="text-xs text-slate-600 mt-1">
              Hỗ trợ bảo hành trực tiếp tại cửa hàng nhanTech và trung tâm ủy quyền.
            </p>
          </div>
        </div>
        <div className="bg-white p-6 rounded-2xl border border-slate-200 flex items-start gap-3.5">
          <Truck className="h-6 w-6 text-emerald-600 shrink-0 mt-0.5" />
          <div>
            <h3 className="font-semibold text-slate-900 text-sm">Tồn kho minh bạch theo thời gian thực</h3>
            <p className="text-xs text-slate-600 mt-1">
              Hiển thị chính xác số lượng có thể bán cho từng biến thể SKU.
            </p>
          </div>
        </div>
        <div className="bg-white p-6 rounded-2xl border border-slate-200 flex items-start gap-3.5">
          <Smartphone className="h-6 w-6 text-indigo-600 shrink-0 mt-0.5" />
          <div>
            <h3 className="font-semibold text-slate-900 text-sm">Hệ sinh thái công nghệ đa dạng</h3>
            <p className="text-xs text-slate-600 mt-1">
              Điện thoại, tablet, tai nghe và phụ kiện sạc cáp chọn lọc kỹ lưỡng.
            </p>
          </div>
        </div>
      </section>
    </div>
  );
}
