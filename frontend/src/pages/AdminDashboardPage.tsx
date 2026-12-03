import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Lock, RefreshCw, Unlock, UserCog, UserPlus, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ApiError, apiRequest } from '../lib/api';
import type { AuditLogDto, PageResponse, RoleDto, UserStatus, UserSummary } from '../types/auth';

const ROLE_OPTIONS: Array<{ code: string; name: string; description: string }> = [
  { code: 'CUSTOMER', name: 'Khách hàng', description: 'Mua sắm, giỏ hàng và theo dõi đơn hàng cá nhân' },
  { code: 'STAFF', name: 'Nhân viên', description: 'Quản lý sản phẩm và xử lý đơn hàng (không quản lý kho/tài khoản)' },
  { code: 'ADMIN', name: 'Quản trị viên', description: 'Quản trị toàn hệ thống, kho hàng và tài khoản' },
];

export function AdminDashboardPage() {
  const { hasRole } = useAuth();
  const isAdmin = hasRole('ADMIN');
  const [tab, setTab] = useState<'users' | 'audit'>('users');

  const [roles, setRoles] = useState<RoleDto[]>([]);

  const [users, setUsers] = useState<UserSummary[]>([]);
  const [usersTotal, setUsersTotal] = useState(0);
  const [usersPage, setUsersPage] = useState(0);
  const [usersTotalPages, setUsersTotalPages] = useState(0);
  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [roleFilter, setRoleFilter] = useState<string>('');

  const [auditLogs, setAuditLogs] = useState<AuditLogDto[]>([]);
  const [auditTotal, setAuditTotal] = useState(0);
  const [auditPage, setAuditPage] = useState(0);
  const [auditTotalPages, setAuditTotalPages] = useState(0);
  const [auditActionFilter, setAuditActionFilter] = useState('');

  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [modalError, setModalError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  // Create user modal (strictly 1 role per account)
  const [createOpen, setCreateOpen] = useState(false);
  const [newEmail, setNewEmail] = useState('');
  const [newFullName, setNewFullName] = useState('');
  const [newPhone, setNewPhone] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [newRole, setNewRole] = useState<string>('STAFF');
  const [savingUser, setSavingUser] = useState(false);

  // Lock/Unlock modal
  const [lockTarget, setLockTarget] = useState<UserSummary | null>(null);
  const [lockReason, setLockReason] = useState('');

  // Edit User Role modal (strictly 1 role per account)
  const [roleTarget, setRoleTarget] = useState<UserSummary | null>(null);
  const [selectedUserRole, setSelectedUserRole] = useState<string>('CUSTOMER');

  const loadData = useCallback(async () => {
    if (!isAdmin) return;
    setLoading(true);
    try {
      const userParams = new URLSearchParams({ page: String(usersPage), size: '15' });
      if (keyword.trim()) userParams.set('keyword', keyword.trim());
      if (statusFilter) userParams.set('status', statusFilter);
      if (roleFilter) userParams.set('role', roleFilter);

      const auditParams = new URLSearchParams({ page: String(auditPage), size: '20' });
      if (auditActionFilter.trim()) auditParams.set('action', auditActionFilter.trim());

      const [rolesRes, usersRes, auditRes] = await Promise.all([
        apiRequest<RoleDto[]>('/api/v1/admin/roles'),
        apiRequest<PageResponse<UserSummary>>(`/api/v1/admin/users?${userParams.toString()}`),
        apiRequest<PageResponse<AuditLogDto>>(`/api/v1/admin/audit-logs?${auditParams.toString()}`),
      ]);

      setRoles(rolesRes.data);
      setUsers(usersRes.data.items);
      setUsersTotal(usersRes.data.totalElements);
      setUsersTotalPages(usersRes.data.totalPages);
      setAuditLogs(auditRes.data.items);
      setAuditTotal(auditRes.data.totalElements);
      setAuditTotalPages(auditRes.data.totalPages);
    } catch (err) {
      setFeedback({
        type: 'err',
        text: err instanceof ApiError ? err.message : 'Không thể tải dữ liệu quản trị',
      });
    } finally {
      setLoading(false);
    }
  }, [isAdmin, usersPage, keyword, statusFilter, roleFilter, auditPage, auditActionFilter]);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const roleChoices = roles.length > 0 ? roles : ROLE_OPTIONS;

  const handleCreateUser = async (e: FormEvent) => {
    e.preventDefault();
    setSavingUser(true);
    setFeedback(null);
    setModalError(null);
    try {
      await apiRequest<UserSummary>('/api/v1/admin/users', {
        method: 'POST',
        body: JSON.stringify({
          email: newEmail.trim(),
          fullName: newFullName.trim(),
          phone: newPhone.trim(),
          password: newPassword,
          roles: [newRole],
        }),
      });
      setFeedback({ type: 'ok', text: `Đã tạo tài khoản ${newEmail.trim()} với vai trò ${newRole}.` });
      setCreateOpen(false);
      setNewEmail('');
      setNewFullName('');
      setNewPhone('');
      setNewPassword('');
      setNewRole('STAFF');
      await loadData();
    } catch (err) {
      setModalError(err instanceof ApiError ? err.message : 'Không thể tạo tài khoản');
    } finally {
      setSavingUser(false);
    }
  };

  const handleConfirmToggleLock = async (e: FormEvent) => {
    e.preventDefault();
    if (!lockTarget) return;
    const nextStatus: UserStatus = lockTarget.status === 'LOCKED' ? 'ACTIVE' : 'LOCKED';
    setFeedback(null);
    setModalError(null);
    try {
      await apiRequest<UserSummary>(`/api/v1/admin/users/${lockTarget.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({
          status: nextStatus,
          reason: nextStatus === 'LOCKED' ? lockReason.trim() : null,
        }),
      });
      setFeedback({
        type: 'ok',
        text:
          nextStatus === 'LOCKED'
            ? `Đã khóa tài khoản ${lockTarget.email} và thu hồi phiên đăng nhập.`
            : `Đã mở khóa tài khoản ${lockTarget.email}.`,
      });
      setLockTarget(null);
      setLockReason('');
      await loadData();
    } catch (err) {
      setModalError(err instanceof ApiError ? err.message : 'Không thể cập nhật trạng thái');
    }
  };

  const handleSaveUserRole = async () => {
    if (!roleTarget || !selectedUserRole) return;
    setFeedback(null);
    setModalError(null);
    try {
      await apiRequest<UserSummary>(`/api/v1/admin/users/${roleTarget.id}/roles`, {
        method: 'PUT',
        body: JSON.stringify({ roles: [selectedUserRole] }),
      });
      setFeedback({
        type: 'ok',
        text: `Đã cập nhật vai trò cho ${roleTarget.email}: ${selectedUserRole}`,
      });
      setRoleTarget(null);
      await loadData();
    } catch (err) {
      setModalError(err instanceof ApiError ? err.message : 'Không thể cập nhật vai trò');
    }
  };

  if (!isAdmin) {
    return null;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex gap-2">
          <button
            onClick={() => setTab('users')}
            className={`px-4 py-2 rounded-xl text-sm font-medium ${
              tab === 'users' ? 'bg-brand-600 text-white' : 'bg-white text-slate-700 border border-slate-200'
            }`}
          >
            Người dùng & Nhân viên ({usersTotal})
          </button>
          <button
            onClick={() => setTab('audit')}
            className={`px-4 py-2 rounded-xl text-sm font-medium ${
              tab === 'audit' ? 'bg-brand-600 text-white' : 'bg-white text-slate-700 border border-slate-200'
            }`}
          >
            Nhật ký Audit ({auditTotal})
          </button>
        </div>

        <button
          onClick={() => void loadData()}
          disabled={loading}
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

      {tab === 'users' && (
        <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap gap-2 flex-1">
              <input
                type="text"
                value={keyword}
                onChange={(e) => {
                  setUsersPage(0);
                  setKeyword(e.target.value);
                }}
                placeholder="Tìm email, họ tên, SĐT..."
                className="max-w-xs w-full px-3.5 py-2 rounded-xl border border-slate-300 text-sm"
              />
              <select
                value={statusFilter}
                onChange={(e) => {
                  setUsersPage(0);
                  setStatusFilter(e.target.value);
                }}
                className="px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
              >
                <option value="">Tất cả trạng thái</option>
                <option value="ACTIVE">ACTIVE</option>
                <option value="LOCKED">LOCKED</option>
                <option value="PENDING_VERIFICATION">PENDING_VERIFICATION</option>
              </select>
              <select
                value={roleFilter}
                onChange={(e) => {
                  setUsersPage(0);
                  setRoleFilter(e.target.value);
                }}
                className="px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
              >
                <option value="">Tất cả vai trò</option>
                {roleChoices.map((r) => (
                  <option key={r.code} value={r.code}>
                    {r.code}
                  </option>
                ))}
              </select>
            </div>

            <button
              type="button"
              onClick={() => {
                setModalError(null);
                setCreateOpen(true);
              }}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-brand-600 text-white text-xs font-semibold hover:bg-brand-700"
            >
              <UserPlus className="h-4 w-4" />
              Tạo nhân viên / tài khoản
            </button>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-slate-600 border-b border-slate-200">
                <tr>
                  <th className="py-2.5 px-3">Email</th>
                  <th className="py-2.5 px-3">Họ tên & SĐT</th>
                  <th className="py-2.5 px-3">Trạng thái</th>
                  <th className="py-2.5 px-3">Vai trò</th>
                  <th className="py-2.5 px-3 text-right">Thao tác</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {users.map((u) => (
                  <tr key={u.id}>
                    <td className="py-2.5 px-3 font-medium">
                      <div>{u.email}</div>
                      {u.lockReason && (
                        <div className="text-[11px] text-rose-600">Lý do khóa: {u.lockReason}</div>
                      )}
                    </td>
                    <td className="py-2.5 px-3">
                      <div>{u.fullName}</div>
                      {u.phone && <div className="text-xs text-slate-400">{u.phone}</div>}
                    </td>
                    <td className="py-2.5 px-3">
                      <span
                        className={`px-2 py-0.5 rounded-full text-xs font-medium ${
                          u.status === 'ACTIVE'
                            ? 'bg-emerald-50 text-emerald-700'
                            : u.status === 'LOCKED'
                            ? 'bg-rose-50 text-rose-700'
                            : 'bg-amber-50 text-amber-700'
                        }`}
                      >
                        {u.status}
                      </span>
                    </td>
                    <td className="py-2.5 px-3">
                      <span className="px-2 py-0.5 rounded bg-slate-100 text-slate-700 text-xs font-medium">
                        {u.roles[0] ?? 'CUSTOMER'}
                      </span>
                    </td>
                    <td className="py-2.5 px-3 text-right space-x-2 whitespace-nowrap">
                      <button
                        type="button"
                        onClick={() => {
                          setModalError(null);
                          setRoleTarget(u);
                          setSelectedUserRole(u.roles[0] ?? 'CUSTOMER');
                        }}
                        className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg border border-slate-300 text-xs hover:bg-slate-50"
                      >
                        <UserCog className="h-3.5 w-3.5" />
                        Đổi vai trò
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          setModalError(null);
                          setLockTarget(u);
                          setLockReason(u.status === 'LOCKED' ? '' : 'Vi phạm chính sách vận hành');
                        }}
                        className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-lg border text-xs ${
                          u.status === 'LOCKED'
                            ? 'border-emerald-300 text-emerald-700 hover:bg-emerald-50'
                            : 'border-rose-300 text-rose-700 hover:bg-rose-50'
                        }`}
                      >
                        {u.status === 'LOCKED' ? <Unlock className="h-3.5 w-3.5" /> : <Lock className="h-3.5 w-3.5" />}
                        {u.status === 'LOCKED' ? 'Mở khóa' : 'Khóa'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {usersTotalPages > 1 && (
            <div className="flex items-center justify-between text-xs text-slate-600 pt-2">
              <span>Trang {usersPage + 1} / {usersTotalPages}</span>
              <div className="flex gap-2">
                <button
                  disabled={usersPage === 0}
                  onClick={() => setUsersPage((p) => Math.max(0, p - 1))}
                  className="px-3 py-1 rounded-lg border border-slate-200 disabled:opacity-50"
                >
                  Trước
                </button>
                <button
                  disabled={usersPage + 1 >= usersTotalPages}
                  onClick={() => setUsersPage((p) => p + 1)}
                  className="px-3 py-1 rounded-lg border border-slate-200 disabled:opacity-50"
                >
                  Sau
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {tab === 'audit' && (
        <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
          <div className="flex gap-2">
            <input
              type="text"
              value={auditActionFilter}
              onChange={(e) => {
                setAuditPage(0);
                setAuditActionFilter(e.target.value);
              }}
              placeholder="Lọc mã hành động (VD: ORDER_STATUS_UPDATED, ACCESS_DENIED...)"
              className="max-w-md w-full px-3.5 py-2 rounded-xl border border-slate-300 text-sm"
            />
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-xs text-left">
              <thead className="bg-slate-50 text-slate-600 border-b border-slate-200">
                <tr>
                  <th className="py-2 px-3">Thời gian</th>
                  <th className="py-2 px-3">Tác nhân</th>
                  <th className="py-2 px-3">Hành động</th>
                  <th className="py-2 px-3">Kết quả</th>
                  <th className="py-2 px-3">Chi tiết</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {auditLogs.map((log) => (
                  <tr key={log.id}>
                    <td className="py-2 px-3 whitespace-nowrap text-slate-500">
                      {new Date(log.createdAt).toLocaleString('vi-VN')}
                    </td>
                    <td className="py-2 px-3">{log.actorEmail ?? `#${log.actorUserId ?? 'SYS'}`}</td>
                    <td className="py-2 px-3 font-mono font-semibold">{log.action}</td>
                    <td className="py-2 px-3">
                      <span
                        className={`px-2 py-0.5 rounded-full ${
                          log.outcome === 'SUCCESS'
                            ? 'bg-emerald-50 text-emerald-700'
                            : 'bg-rose-50 text-rose-700'
                        }`}
                      >
                        {log.outcome}
                      </span>
                    </td>
                    <td className="py-2 px-3 text-slate-600">{log.details}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {auditTotalPages > 1 && (
            <div className="flex items-center justify-between text-xs text-slate-600 pt-2">
              <span>Trang {auditPage + 1} / {auditTotalPages}</span>
              <div className="flex gap-2">
                <button
                  disabled={auditPage === 0}
                  onClick={() => setAuditPage((p) => Math.max(0, p - 1))}
                  className="px-3 py-1 rounded-lg border border-slate-200 disabled:opacity-50"
                >
                  Trước
                </button>
                <button
                  disabled={auditPage + 1 >= auditTotalPages}
                  onClick={() => setAuditPage((p) => p + 1)}
                  className="px-3 py-1 rounded-lg border border-slate-200 disabled:opacity-50"
                >
                  Sau
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {/* Create Staff/User Modal (Single Role Only) */}
      {createOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-sm p-4">
          <form
            onSubmit={handleCreateUser}
            className="w-full max-w-md bg-white rounded-2xl border border-slate-200 shadow-2xl overflow-hidden"
          >
            <div className="flex items-center justify-between px-5 py-3.5 border-b border-slate-100">
              <div className="font-bold text-slate-900 text-sm">Tạo tài khoản mới</div>
              <button type="button" onClick={() => setCreateOpen(false)} className="text-slate-400 hover:text-slate-700">
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="p-5 space-y-3 text-sm">
              {modalError && (
                <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-xs">
                  {modalError}
                </div>
              )}
              <input
                type="email"
                required
                value={newEmail}
                onChange={(e) => setNewEmail(e.target.value)}
                placeholder="Email *"
                className="w-full px-3 py-2 rounded-lg border border-slate-300"
              />
              <input
                required
                value={newFullName}
                onChange={(e) => setNewFullName(e.target.value)}
                placeholder="Họ và tên *"
                className="w-full px-3 py-2 rounded-lg border border-slate-300"
              />
              <input
                type="tel"
                required
                value={newPhone}
                onChange={(e) => setNewPhone(e.target.value)}
                placeholder="Số điện thoại *"
                className="w-full px-3 py-2 rounded-lg border border-slate-300"
              />
              <input
                type="password"
                required
                minLength={8}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                placeholder="Mật khẩu ban đầu (tối thiểu 8 ký tự) *"
                className="w-full px-3 py-2 rounded-lg border border-slate-300"
              />
              <div>
                <div className="text-xs font-semibold text-slate-700 mb-1.5">Vai trò tài khoản (chọn 1) *</div>
                <div className="space-y-1.5">
                  {roleChoices.map((r) => (
                    <label key={r.code} className="flex items-start gap-2 p-2 rounded-lg border border-slate-200 cursor-pointer text-xs">
                      <input
                        type="radio"
                        name="createUserRole"
                        checked={newRole === r.code}
                        onChange={() => setNewRole(r.code)}
                        className="mt-0.5"
                      />
                      <div>
                        <span className="font-semibold text-slate-900">{r.code} ({r.name})</span>
                        {r.description && <div className="text-slate-500">{r.description}</div>}
                      </div>
                    </label>
                  ))}
                </div>
              </div>
            </div>
            <div className="flex justify-end gap-2 px-5 py-3.5 bg-slate-50 border-t border-slate-100">
              <button
                type="button"
                onClick={() => setCreateOpen(false)}
                className="px-4 py-1.5 rounded-lg border border-slate-300 bg-white text-xs font-medium"
              >
                Hủy
              </button>
              <button
                type="submit"
                disabled={savingUser || !newRole}
                className="px-4 py-1.5 rounded-lg bg-brand-600 text-white text-xs font-semibold disabled:opacity-50"
              >
                {savingUser ? 'Đang tạo...' : 'Tạo tài khoản'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Lock / Unlock Modal */}
      {lockTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-sm p-4">
          <form
            onSubmit={handleConfirmToggleLock}
            className="w-full max-w-md bg-white rounded-2xl border border-slate-200 shadow-2xl overflow-hidden"
          >
            <div className="flex items-center justify-between px-5 py-3.5 border-b border-slate-100">
              <div className="font-bold text-slate-900 text-sm">
                {lockTarget.status === 'LOCKED' ? 'Mở khóa tài khoản' : 'Khóa tài khoản'}
              </div>
              <button type="button" onClick={() => setLockTarget(null)} className="text-slate-400 hover:text-slate-700">
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="p-5 space-y-3 text-sm">
              {modalError && (
                <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-xs">
                  {modalError}
                </div>
              )}
              <p className="text-slate-600">
                Tài khoản: <strong>{lockTarget.email}</strong>
              </p>
              {lockTarget.status !== 'LOCKED' ? (
                <div>
                  <label className="block text-xs font-medium text-slate-700 mb-1">
                    Lý do khóa tài khoản *
                  </label>
                  <textarea
                    required
                    rows={3}
                    value={lockReason}
                    onChange={(e) => setLockReason(e.target.value)}
                    placeholder="Nhập lý do khóa (sẽ ghi vào Audit Log và thu hồi mọi phiên hiện tại)..."
                    className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
                  />
                </div>
              ) : (
                <p className="text-xs text-slate-500">
                  Mở khóa sẽ khôi phục trạng thái ACTIVE cho tài khoản này.
                </p>
              )}
            </div>
            <div className="flex justify-end gap-2 px-5 py-3.5 bg-slate-50 border-t border-slate-100">
              <button
                type="button"
                onClick={() => setLockTarget(null)}
                className="px-4 py-1.5 rounded-lg border border-slate-300 bg-white text-xs font-medium"
              >
                Hủy
              </button>
              <button
                type="submit"
                className={`px-4 py-1.5 rounded-lg text-white text-xs font-semibold ${
                  lockTarget.status === 'LOCKED' ? 'bg-emerald-600' : 'bg-rose-600'
                }`}
              >
                {lockTarget.status === 'LOCKED' ? 'Xác nhận mở khóa' : 'Xác nhận khóa'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Assign Single User Role Modal */}
      {roleTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-sm p-4">
          <div className="w-full max-w-md bg-white rounded-2xl border border-slate-200 shadow-2xl overflow-hidden">
            <div className="flex items-center justify-between px-5 py-3.5 border-b border-slate-100">
              <div className="font-bold text-slate-900 text-sm">Đổi vai trò: {roleTarget.email}</div>
              <button type="button" onClick={() => setRoleTarget(null)} className="text-slate-400 hover:text-slate-700">
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="p-5 space-y-2.5 text-sm">
              {modalError && (
                <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-xs">
                  {modalError}
                </div>
              )}
              {roleChoices.map((r) => (
                <label key={r.code} className="flex items-start gap-2.5 p-2.5 rounded-xl border border-slate-200 cursor-pointer">
                  <input
                    type="radio"
                    name="editUserRole"
                    checked={selectedUserRole === r.code}
                    onChange={() => setSelectedUserRole(r.code)}
                    className="mt-1"
                  />
                  <div>
                    <div className="font-semibold text-slate-900">{r.code} ({r.name})</div>
                    {r.description && <div className="text-xs text-slate-500">{r.description}</div>}
                  </div>
                </label>
              ))}
            </div>
            <div className="flex justify-end gap-2 px-5 py-3.5 bg-slate-50 border-t border-slate-100">
              <button
                type="button"
                onClick={() => setRoleTarget(null)}
                className="px-4 py-1.5 rounded-lg border border-slate-300 bg-white text-xs font-medium"
              >
                Hủy
              </button>
              <button
                type="button"
                disabled={!selectedUserRole}
                onClick={() => void handleSaveUserRole()}
                className="px-4 py-1.5 rounded-lg bg-brand-600 text-white text-xs font-semibold disabled:opacity-50"
              >
                Lưu vai trò
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
