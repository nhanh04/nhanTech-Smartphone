import { LogOut, ShieldCheck, Smartphone, User, UserPlus } from 'lucide-react';
import { Link, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function StorefrontLayout() {
  const { user, isAuthenticated, logout, hasRole } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/dang-nhap');
  };

  const canAccessAdmin = hasRole('ADMIN') || hasRole('STAFF');

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <header className="sticky top-0 z-30 bg-white border-b border-slate-200">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
          <Link to="/" className="flex items-center gap-2.5 text-slate-900 font-bold text-lg">
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-brand-600 text-white shadow-sm">
              <Smartphone className="h-5 w-5" />
            </span>
            <span>
              nhan<span className="text-brand-600">Tech</span>
            </span>
          </Link>

          <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-slate-600">
            <Link to="/" className="hover:text-brand-600 transition-colors">
              Trang chủ
            </Link>
            <span className="text-slate-400 cursor-not-allowed" title="Triển khai ở Phase 3">
              Sản phẩm (Phase 3)
            </span>
            <span className="text-slate-400 cursor-not-allowed" title="Triển khai ở Phase 7">
              AI Tư vấn (Phase 7)
            </span>
          </nav>

          <div className="flex items-center gap-3">
            {isAuthenticated && user ? (
              <>
                {canAccessAdmin && (
                  <Link
                    to="/admin"
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium bg-indigo-50 text-indigo-700 hover:bg-indigo-100 transition-colors"
                  >
                    <ShieldCheck className="h-4 w-4" />
                    Quản trị
                  </Link>
                )}
                <Link
                  to="/tai-khoan"
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-100 transition-colors"
                >
                  <User className="h-4 w-4" />
                  <span className="hidden sm:inline">{user.fullName}</span>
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
          © 2026 nhanTech — SmartTech AI Store • Kiến trúc Modular Monolith (Phase 1: Nền tảng & Tài khoản)
        </div>
      </footer>
    </div>
  );
}
