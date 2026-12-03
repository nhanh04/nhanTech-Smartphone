import { useState, type FormEvent } from 'react';
import { LogOut, Search, ShieldCheck, ShoppingCart, Smartphone, User, UserPlus } from 'lucide-react';
import { Link, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

export function StorefrontLayout() {
  const { user, isAuthenticated, logout, hasRole } = useAuth();
  const { cart } = useCart();
  const navigate = useNavigate();
  const [searchInput, setSearchInput] = useState('');

  const handleLogout = async () => {
    await logout();
    navigate('/dang-nhap');
  };

  const handleSearch = (e: FormEvent) => {
    e.preventDefault();
    const q = searchInput.trim();
    navigate(q ? `/san-pham?keyword=${encodeURIComponent(q)}` : '/san-pham');
  };

  const isAdminAccount = hasRole('ADMIN');
  const canAccessAdmin = isAdminAccount || hasRole('STAFF');
  const cartCount = cart?.totalQuantity ?? 0;

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <header className="sticky top-0 z-30 bg-white border-b border-slate-200">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
          <Link to="/" className="flex items-center gap-2.5 text-slate-900 font-bold text-lg shrink-0">
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-brand-600 text-white shadow-sm">
              <Smartphone className="h-5 w-5" />
            </span>
            <span>
              nhan<span className="text-brand-600">Tech</span>
            </span>
          </Link>

          <form onSubmit={handleSearch} className="hidden md:flex flex-1 max-w-md relative">
            <input
              type="text"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Tìm điện thoại, iPad, tai nghe, sạc Anker..."
              className="w-full pl-4 pr-10 py-2 rounded-xl border border-slate-200 bg-slate-50 text-sm focus:bg-white focus:outline-none focus:ring-2 focus:ring-brand-500"
            />
            <button
              type="submit"
              aria-label="Tìm kiếm"
              className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-brand-600"
            >
              <Search className="h-4 w-4" />
            </button>
          </form>

          <nav className="hidden lg:flex items-center gap-5 text-sm font-medium text-slate-600">
            <Link to="/" className="hover:text-brand-600 transition-colors">
              Trang chủ
            </Link>
            <Link to="/san-pham" className="hover:text-brand-600 transition-colors">
              Sản phẩm
            </Link>
            {isAuthenticated && !isAdminAccount && (
              <Link to="/don-hang" className="hover:text-brand-600 transition-colors">
                Đơn hàng
              </Link>
            )}
          </nav>

          <div className="flex items-center gap-2 sm:gap-3">
            {!isAdminAccount && (
              <Link
                to="/gio-hang"
                className="relative inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-100 transition-colors"
                title="Giỏ hàng"
              >
                <ShoppingCart className="h-4 w-4" />
                <span className="hidden sm:inline">Giỏ hàng</span>
                {cartCount > 0 && (
                  <span className="px-1.5 py-0.5 min-w-[20px] text-center rounded-full bg-brand-600 text-white text-[11px] font-bold">
                    {cartCount}
                  </span>
                )}
              </Link>
            )}

            {isAuthenticated && user ? (
              <>
                {canAccessAdmin && (
                  <Link
                    to="/admin"
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium bg-indigo-50 text-indigo-700 hover:bg-indigo-100 transition-colors"
                  >
                    <ShieldCheck className="h-4 w-4" />
                    <span className="hidden sm:inline">Quản trị</span>
                  </Link>
                )}
                <Link
                  to="/tai-khoan"
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-100 transition-colors"
                >
                  <User className="h-4 w-4" />
                  <span className="hidden sm:inline max-w-[120px] truncate">{user.fullName}</span>
                </Link>
                <button
                  onClick={handleLogout}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium text-rose-600 hover:bg-rose-50 transition-colors"
                >
                  <LogOut className="h-4 w-4" />
                  <span className="hidden sm:inline">Đăng xuất</span>
                </button>
              </>
            ) : (
              <>
                <Link
                  to="/dang-nhap"
                  className="px-3.5 py-2 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-100 transition-colors"
                >
                  Đăng nhập
                </Link>
                <Link
                  to="/dang-ky"
                  className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-sm font-medium bg-brand-600 text-white hover:bg-brand-700 transition-colors shadow-sm"
                >
                  <UserPlus className="h-4 w-4" />
                  Đăng ký
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      <main className="flex-1">
        <Outlet />
      </main>

      <footer className="bg-white border-t border-slate-200 py-6 text-center text-sm text-slate-500">
        <div className="max-w-7xl mx-auto px-4">
          © 2026 nhanTech — SmartTech AI Store • Kiến trúc Modular Monolith (Phase 3: Storefront & Giỏ hàng)
        </div>
      </footer>
    </div>
  );
}
