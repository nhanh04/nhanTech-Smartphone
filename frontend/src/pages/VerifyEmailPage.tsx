import { useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { ApiError, apiRequest } from '../lib/api';

export function VerifyEmailPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const [email, setEmail] = useState(searchParams.get('email') ?? '');
  const [otp, setOtp] = useState('');
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [resending, setResending] = useState(false);

  const handleVerify = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);
    setSubmitting(true);

    try {
      const res = await apiRequest<void>(
        '/api/v1/auth/verify-email',
        {
          method: 'POST',
          body: JSON.stringify({ email, otp }),
        },
        false
      );
      setMessage(res.message);
      setTimeout(() => navigate('/dang-nhap'), 1200);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Xác minh thất bại');
    } finally {
      setSubmitting(false);
    }
  };

  const handleResend = async () => {
    if (!email) {
      setError('Vui lòng nhập email để gửi lại mã');
      return;
    }
    setError(null);
    setMessage(null);
    setResending(true);
    try {
      const res = await apiRequest<void>(
        '/api/v1/auth/resend-verification-otp',
        {
          method: 'POST',
          body: JSON.stringify({ email }),
        },
        false
      );
      setMessage(res.message);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Không thể gửi lại mã OTP');
    } finally {
      setResending(false);
    }
  };

  return (
    <div className="max-w-md mx-auto my-12 px-4">
      <div className="bg-white rounded-2xl border border-slate-200 p-8 shadow-sm space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Xác minh Email</h1>
          <p className="text-sm text-slate-500 mt-1">
            Nhập mã OTP 6 chữ số đã được gửi tới email của bạn.
          </p>
        </div>

        {error && (
          <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-sm">
            {error}
          </div>
        )}
        {message && (
          <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-700 text-sm">
            {message}
          </div>
        )}

        <form onSubmit={handleVerify} className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Email</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Mã OTP (6 chữ số)</label>
            <input
              type="text"
              required
              maxLength={6}
              pattern="\d{6}"
              value={otp}
              onChange={(e) => setOtp(e.target.value.replace(/\D/g, ''))}
              placeholder="000000"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-center text-lg font-mono tracking-[0.4em] focus:outline-none focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full py-2.5 rounded-xl bg-brand-600 text-white font-semibold text-sm hover:bg-brand-700 disabled:opacity-60 transition-colors"
          >
            {submitting ? 'Đang xác minh...' : 'Xác minh tài khoản'}
          </button>
        </form>

        <div className="flex items-center justify-between text-sm">
          <button
            type="button"
            disabled={resending}
            onClick={handleResend}
            className="text-brand-600 font-medium hover:underline disabled:opacity-50"
          >
            {resending ? 'Đang gửi...' : 'Gửi lại mã OTP'}
          </button>
          <Link to="/dang-nhap" className="text-slate-600 hover:underline">
            Về đăng nhập
          </Link>
        </div>
      </div>
    </div>
  );
}
