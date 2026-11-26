import { useCallback, useEffect, useState } from 'react';
import { RefreshCw, ShieldCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ApiError, apiRequest } from '../lib/api';
import type { AuditLogDto, PageResponse, RoleDto, UserSummary } from '../types/auth';

export function AdminDashboardPage() {
  const { user, hasPermission } = useAuth();
  const [tab, setTab] = useState<'rbac' | 'users' | 'audit'>('rbac');

  const [users, setUsers] = useState<UserSummary[]>([]);
  const [roles, setRoles] = useState<RoleDto[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditLogDto[]>([]);
  const [keyword, setKeyword] = useState('');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [loading, setLoading] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setFeedback(null);
    try {
      const tasks: Promise<void>[] = [];
      if (hasPermission('ROLE_READ')) {
        tasks.push(
          apiRequest<RoleDto[]>('/api/v1/admin/roles').then((res) => setRoles(res.data))
        );
      }
      if (hasPermission('USER_READ')) {
        const q = keyword.trim() ? `?keyword=${encodeURIComponent(keyword.trim())}` : '';
        tasks.push(
          apiRequest<PageResponse<UserSummary>>(`/api/v1/admin/users${q}`).then((res) =>
            setUsers(res.data.items)
          )
        );
      }
      if (hasPermission('AUDIT_READ')) {
        tasks.push(
          apiRequest<PageResponse<AuditLogDto>>('/api/v1/admin/audit-logs?size=20').then((res) =>
            setAuditLogs(res.data.items)
          )
        );
      }
      await Promise.all(tasks);
    } catch (err) {
      setFeedback({
        type: 'err',
        text: err instanceof ApiError ? err.message : 'Không thể tải dữ liệu quản trị',
      });
    } finally {
      setLoading(false);
    }
  }, [hasPermission, keyword]);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const handleToggleLock = async (target: UserSummary) => {
    const nextStatus = target.status === 'LOCKED' ? 'ACTIVE' : 'LOCKED';
    const reason =
      nextStatus === 'LOCKED'
        ? window.prompt(`Nhập lý do khóa tài khoản ${target.email}:`, 'Vi phạm chính sách')
        : null;
    if (nextStatus === 'LOCKED' && !reason) return;

    try {
      await apiRequest<UserSummary>(`/api/v1/admin/users/${target.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status: nextStatus, reason }),
      });
      setFeedback({ type: 'ok', text: `Đã cập nhật trạng thái cho ${target.email}` });
      await loadData();
    } catch (err) {
      setFeedback({
        type: 'err',
        text: err instanceof ApiError ? err.message : 'Không thể cập nhật trạng thái',
      });
    }
  };

  const handleAssignRole = async (target: UserSummary, roleCode: string) => {
    try {
      await apiRequest<UserSummary>(`/api/v1/admin/users/${target.id}/roles`, {
        method: 'PUT',
        body: JSON.stringify({ roles: [roleCode] }),
      });
      setFeedback({ type: 'ok', text: `Đã gán vai trò ${roleCode} cho ${target.email}` });
      await loadData();
    } catch (err) {
      setFeedback({
        type: 'err',
        text: err instanceof ApiError ? err.message : 'Không thể cập nhật vai trò',
      });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex gap-2">
          <button
            onClick={() => setTab('rbac')}
            className={`px-4 py-2 rounded-xl text-sm font-medium ${
              tab === 'rbac' ? 'bg-brand-600 text-white' : 'bg-white text-slate-700 border border-slate-200'
            }`}
          >
            Tổng quan RBAC
          </button>
          <button
            onClick={() => setTab('users')}
            className={`px-4 py-2 rounded-xl text-sm font-medium ${
              tab === 'users' ? 'bg-brand-600 text-white' : 'bg-white text-slate-700 border border-slate-200'
            }`}
          >
            Người dùng ({users.length})
          </button>
          <button
            onClick={() => setTab('audit')}
            className={`px-4 py-2 rounded-xl text-sm font-medium ${
              tab === 'audit' ? 'bg-brand-600 text-white' : 'bg-white text-slate-700 border border-slate-200'
            }`}
          >
            Nhật ký Audit ({auditLogs.length})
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

      {tab === 'rbac' && (
        <div className="space-y-6">
          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-3">
            <div className="flex items-center gap-2 text-slate-900 font-semibold">
              <ShieldCheck className="h-5 w-5 text-brand-600" />
              Phiên quản trị hiện tại
            </div>
            <p className="text-sm text-slate-600">
              Vai trò: <strong>{user?.roles.join(', ')}</strong> • Quyền:{' '}
              <span className="font-mono text-xs">{user?.permissions.join(', ')}</span>
            </p>
          </div>

          {hasPermission('ROLE_READ') ? (
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {roles.map((r) => (
                <div key={r.id} className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-bold text-slate-900">{r.code}</span>
                    <span className="text-xs px-2 py-0.5 rounded bg-slate-100 text-slate-600">
                      {r.name}
                    </span>
                  </div>
                  <p className="text-xs text-slate-500">{r.description}</p>
                  <div className="flex flex-wrap gap-1 pt-2">
                    {r.permissions.length === 0 ? (
                      <span className="text-xs text-slate-400">Không có quyền quản trị</span>
                    ) : (
                      r.permissions.map((p) => (
                        <span key={p} className="px-2 py-0.5 rounded bg-blue-50 text-brand-700 text-[11px] font-mono">
                          {p}
                        </span>
                      ))
                    )}
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <div className="bg-amber-50 border border-amber-200 text-amber-800 p-4 rounded-xl text-sm">
              Tài khoản của bạn không có quyền <code>ROLE_READ</code> để xem danh sách vai trò.
            </div>
          )}
        </div>
      )}

      {tab === 'users' && (
        <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-4">
          {!hasPermission('USER_READ') ? (
            <div className="text-sm text-amber-700">Bạn không có quyền xem danh sách người dùng (`USER_READ`).</div>
          ) : (
            <>
              <div className="flex gap-2">
                <input
                  type="text"
                  value={keyword}
                  onChange={(e) => setKeyword(e.target.value)}
                  placeholder="Tìm theo email hoặc họ tên..."
                  className="max-w-xs w-full px-3.5 py-2 rounded-xl border border-slate-300 text-sm"
                />
                <button
                  onClick={() => void loadData()}
                  className="px-4 py-2 rounded-xl bg-slate-900 text-white text-sm font-medium"
                >
                  Tìm
                </button>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-sm text-left">
                  <thead className="bg-slate-50 text-slate-600 border-b border-slate-200">
                    <tr>
                      <th className="py-2.5 px-3">Email</th>
                      <th className="py-2.5 px-3">Họ tên</th>
                      <th className="py-2.5 px-3">Trạng thái</th>
                      <th className="py-2.5 px-3">Vai trò</th>
                      <th className="py-2.5 px-3 text-right">Thao tác</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {users.map((u) => (
                      <tr key={u.id}>
                        <td className="py-2.5 px-3 font-medium">{u.email}</td>
                        <td className="py-2.5 px-3">{u.fullName}</td>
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
                        <td className="py-2.5 px-3">{u.roles.join(', ')}</td>
                        <td className="py-2.5 px-3 text-right space-x-2">
                          {hasPermission('ROLE_WRITE') && (
                            <select
                              value={u.roles[0] ?? 'CUSTOMER'}
                              onChange={(e) => void handleAssignRole(u, e.target.value)}
                              className="px-2 py-1 rounded-lg border border-slate-300 text-xs"
                            >
                              <option value="CUSTOMER">CUSTOMER</option>
                              <option value="STAFF">STAFF</option>
                              <option value="ADMIN">ADMIN</option>
                            </select>
                          )}
                          {hasPermission('USER_WRITE') && (
                            <button
                              onClick={() => void handleToggleLock(u)}
                              className="px-2.5 py-1 rounded-lg border border-slate-300 text-xs hover:bg-slate-50"
                            >
                              {u.status === 'LOCKED' ? 'Mở khóa' : 'Khóa'}
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}
        </div>
      )}

      {tab === 'audit' && (
        <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm">
          {!hasPermission('AUDIT_READ') ? (
            <div className="text-sm text-amber-700">Bạn không có quyền xem nhật ký hệ thống (`AUDIT_READ`).</div>
          ) : (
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
          )}
        </div>
      )}
    </div>
  );
}
