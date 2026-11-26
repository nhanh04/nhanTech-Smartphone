import { ArrowRight, CheckCircle2, Lock, Mail, ShieldCheck, Smartphone } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function HomePage() {
  const { isAuthenticated, user } = useAuth();

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-12">
      <section className="rounded-3xl bg-gradient-to-br from-slate-900 via-brand-900 to-brand-700 text-white p-8 md:p-12 shadow-lg">
        <div className="max-w-3xl space-y-5">
          <span className="inline-flex items-center gap-2 px-3 py-1 rounded-full text-xs font-semibold bg-white/15 text-blue-100">
            <Smartphone className="h-3.5 w-3.5" />
            Phase 1 (M1) — Nền tảng & Tài khoản
          </span>
          <h1 className="text-3xl md:text-4xl font-bold tracking-tight">
            Chào mừng đến với nhanTech — SmartTech AI Store
          </h1>
          <p className="text-blue-100 text-base md:text-lg leading-relaxed">
            Hệ thống thương mại điện tử điện thoại & phụ kiện công nghệ xây dựng theo kiến trúc
            Modular Monolith (Spring Boot, Spring AI, React). Hiện đã hoàn thiện nền tảng xác thực
            OTP qua email, JWT Access/Refresh Token, phân quyền RBAC và nhật ký Audit.
          </p>

          <div className="flex flex-wrap gap-3 pt-2">
            {isAuthenticated && user ? (
              <>
                <Link
                  to="/tai-khoan"
                  className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-white text-slate-900 font-semibold text-sm hover:bg-blue-50 transition-colors"
                >
                  Hồ sơ của {user.fullName}
                  <ArrowRight className="h-4 w-4" />
                </Link>
                {(user.roles.includes('ADMIN') || user.roles.includes('STAFF')) && (
                  <Link
                    to="/admin"
                    className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-white/15 text-white font-semibold text-sm hover:bg-white/25 transition-colors"
                  >
                    Vào khu vực Quản trị
                  </Link>
                )}
              </>
            ) : (
              <>
                <Link
                  to="/dang-ky"
                  className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-white text-slate-900 font-semibold text-sm hover:bg-blue-50 transition-colors"
                >
                  Đăng ký tài khoản mới
                  <ArrowRight className="h-4 w-4" />
                </Link>
                <Link
                  to="/dang-nhap"
                  className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-white/15 text-white font-semibold text-sm hover:bg-white/25 transition-colors"
                >
                  Đăng nhập
                </Link>
              </>
            )}
          </div>
        </div>
      </section>

      <section className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm space-y-2">
          <div className="h-10 w-10 rounded-xl bg-blue-50 text-brand-600 flex items-center justify-center">
            <Mail className="h-5 w-5" />
          </div>
          <h3 className="font-semibold text-slate-900">Xác minh OTP 6 chữ số</h3>
          <p className="text-sm text-slate-600">
            Đăng ký tài khoản mới bắt buộc xác minh email qua mã OTP 6 chữ số (có hiệu lực 10 phút).
            Khi chạy Docker local, xem mã tại Mailpit (<code className="text-xs bg-slate-100 px-1 py-0.5 rounded">localhost:8025</code>).
          </p>
        </div>

        <div className="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm space-y-2">
          <div className="h-10 w-10 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
            <Lock className="h-5 w-5" />
          </div>
          <h3 className="font-semibold text-slate-900">JWT & Chống Brute-Force</h3>
          <p className="text-sm text-slate-600">
            Sử dụng JWT Access Token kèm Refresh Token xoay vòng lưu DB để thu hồi ngay khi đăng xuất,
            đặt lại mật khẩu hoặc khóa tài khoản.
          </p>
        </div>

        <div className="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm space-y-2">
          <div className="h-10 w-10 rounded-xl bg-indigo-50 text-indigo-600 flex items-center justify-center">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <h3 className="font-semibold text-slate-900">Phân quyền RBAC & Audit</h3>
          <p className="text-sm text-slate-600">
            Kiểm tra quyền chặt chẽ ở backend cho Customer / Staff / Admin, bảo vệ Admin cuối cùng và
            tự động ghi Audit Log mọi thao tác nhạy cảm.
          </p>
        </div>
      </section>

      <section className="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm">
        <h2 className="text-base font-semibold text-slate-900 mb-3">Trạng thái triển khai Phase 1</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 text-sm text-slate-700">
          {[
            'UC-01 Đăng ký & OTP Email',
            'UC-02 Đăng nhập / Đăng xuất JWT',
            'UC-03 Quên & đặt lại mật khẩu',
            'RBAC + Audit Log + Seed Admin',
          ].map((item) => (
            <div key={item} className="flex items-center gap-2 bg-slate-50 px-3 py-2.5 rounded-xl">
              <CheckCircle2 className="h-4 w-4 text-emerald-600 shrink-0" />
              <span>{item}</span>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
