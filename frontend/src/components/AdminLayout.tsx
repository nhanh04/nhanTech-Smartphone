import { ArrowLeft, Boxes, ClipboardList, LogOut, Package, Shield, Users } from 'lucide-react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function AdminLayout() {
  const { user, logout, hasRole } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/dang-nhap');
  };

  const navClass = (active: boolean) =>
    `flex items-center gap-2.5 px-3 py-2 rounded-lg transition-colors ${
      active ? 'bg-brand-600 text-white' : 'text-slate-300 hover:bg-slate-800'
    }`;

  const isAdmin = hasRole('ADMIN');
  const isStaffOrAdmin = isAdmin || hasRole('STAFF');

  return (
    <div className="h-screen overflow-hidden flex bg-slate-100">
      <aside className="w-64 bg-slate-900 text-slate-200 flex flex-col shrink-0 h-screen overflow-y-auto">
        <div className="h-16 px-5 flex items-center justify-between border-b border-slate-800 shrink-0">
          <span className="font-bold text-white tracking-tight">nhanTech Admin</span>
          <span className="text-[11px] px-2 py-0.5 rounded bg-brand-600 text-white">MVP</span>
        </div>

        <nav className="flex-1 p-3 space-y-1 text-sm">
          {isAdmin && (
            <Link to="/admin" className={navClass(location.pathname === '/admin')}>
              <Users className="h-4 w-4" />
              Tài khoản & Nhật ký
            </Link>
          )}
          {isStaffOrAdmin && (
            <Link to="/admin/orders" className={navClass(location.pathname === '/admin/orders')}>
              <ClipboardList className="h-4 w-4" />
              Quản lý đơn hàng
            </Link>
          )}
          {isStaffOrAdmin && (
            <Link to="/admin/catalog" className={navClass(location.pathname === '/admin/catalog')}>
              <Package className="h-4 w-4" />
              Sản phẩm & Danh mục
            </Link>
          )}
          {isAdmin && (
            <Link to="/admin/inventory" className={navClass(location.pathname === '/admin/inventory')}>
              <Boxes className="h-4 w-4" />
              Quản lý tồn kho
            </Link>
          )}
        </nav>

        <div className="p-4 border-t border-slate-800 space-y-3 text-xs shrink-0">
          <div className="flex items-center gap-2 text-slate-300">
            <Shield className="h-4 w-4 text-brand-500 shrink-0" />
            <div className="truncate">
              <div className="font-medium text-white truncate">{user?.fullName}</div>
              <div className="text-slate-400 truncate">{user?.roles.join(', ')}</div>
            </div>
          </div>
          <div className="flex items-center justify-between gap-2">
            <Link to="/" className="inline-flex items-center gap-1 text-slate-400 hover:text-white">
              <ArrowLeft className="h-3.5 w-3.5" />
              Cửa hàng
            </Link>
            <button
              onClick={handleLogout}
              className="inline-flex items-center gap-1 text-rose-400 hover:text-rose-300"
            >
              <LogOut className="h-3.5 w-3.5" />
              Thoát
            </button>
          </div>
        </div>
      </aside>

      <div className="flex-1 flex flex-col min-w-0 h-screen overflow-hidden">
        <header className="h-16 bg-white border-b border-slate-200 px-6 flex items-center justify-between shrink-0">
          <h1 className="text-base font-semibold text-slate-800">Khu vực Quản trị & Vận hành</h1>
          <span className="text-xs text-slate-500">Email: {user?.email}</span>
        </header>
        <main className="flex-1 p-6 overflow-y-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
