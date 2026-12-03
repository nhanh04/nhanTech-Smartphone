import { ShieldAlert } from 'lucide-react';
import type { ReactNode } from 'react';
import { Link, Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function ProtectedRoute({
  children,
  allowedRoles,
  disallowRoles,
  redirectOnDisallowTo,
}: {
  children: ReactNode;
  allowedRoles?: string[];
  disallowRoles?: string[];
  redirectOnDisallowTo?: string;
}) {
  const { user, isLoading, isAuthenticated } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return (
      <div className="min-h-[50vh] flex items-center justify-center text-slate-500 text-sm">
        Đang tải phiên đăng nhập...
      </div>
    );
  }

  if (!isAuthenticated || !user) {
    return <Navigate to="/dang-nhap" state={{ from: location.pathname }} replace />;
  }

  const isDisallowed = disallowRoles && disallowRoles.some((role) => user.roles.includes(role));
  if (isDisallowed && redirectOnDisallowTo) {
    return <Navigate to={redirectOnDisallowTo} replace />;
  }

  const missingRole = allowedRoles && !allowedRoles.some((role) => user.roles.includes(role));

  if (isDisallowed || missingRole) {
    return (
      <div className="max-w-lg mx-auto my-16 bg-white p-8 rounded-2xl border border-rose-200 text-center shadow-sm">
        <ShieldAlert className="h-12 w-12 text-rose-600 mx-auto mb-3" />
        <h2 className="text-xl font-bold text-slate-900">Không đủ quyền truy cập</h2>
        <p className="text-sm text-slate-600 mt-2">
          Tài khoản hiện tại ({user.roles.join(', ')}) không có quyền vào khu vực này.
        </p>
        <Link
          to="/"
          className="inline-block mt-5 px-4 py-2 rounded-lg bg-brand-600 text-white text-sm font-medium hover:bg-brand-700"
        >
          Về trang chủ
        </Link>
      </div>
    );
  }

  return <>{children}</>;
}
