import type { ApiErrorResponse, ApiResponse, AuthTokenResponse } from '../types/auth';

const STORAGE_KEYS = {
  accessToken: 'nhantech_access_token',
  refreshToken: 'nhantech_refresh_token',
  user: 'nhantech_user',
};

export class ApiError extends Error {
  code: string;
  status: number;
  details: Record<string, string>;

  constructor(code: string, message: string, status: number, details: Record<string, string> = {}) {
    super(message);
    this.code = code;
    this.status = status;
    this.details = details;
  }
}

export function getStoredTokens() {
  return {
    accessToken: localStorage.getItem(STORAGE_KEYS.accessToken),
    refreshToken: localStorage.getItem(STORAGE_KEYS.refreshToken),
  };
}

export function saveAuthSession(session: AuthTokenResponse) {
  localStorage.setItem(STORAGE_KEYS.accessToken, session.accessToken);
  localStorage.setItem(STORAGE_KEYS.refreshToken, session.refreshToken);
  localStorage.setItem(STORAGE_KEYS.user, JSON.stringify(session.user));
}

export function clearAuthSession() {
  localStorage.removeItem(STORAGE_KEYS.accessToken);
  localStorage.removeItem(STORAGE_KEYS.refreshToken);
  localStorage.removeItem(STORAGE_KEYS.user);
}

let refreshPromise: Promise<string | null> | null = null;

async function tryRefreshAccessToken(): Promise<string | null> {
  const { refreshToken } = getStoredTokens();
  if (!refreshToken) return null;

  if (!refreshPromise) {
    refreshPromise = (async () => {
      try {
        const res = await fetch('/api/v1/auth/refresh', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ refreshToken }),
        });
        if (!res.ok) {
          clearAuthSession();
          return null;
        }
        const json = (await res.json()) as ApiResponse<AuthTokenResponse>;
        saveAuthSession(json.data);
        return json.data.accessToken;
      } catch {
        clearAuthSession();
        return null;
      } finally {
        refreshPromise = null;
      }
    })();
  }
  return refreshPromise;
}

export async function apiRequest<T>(
  path: string,
  options: RequestInit = {},
  authRequired = true,
  allowRetry = true
): Promise<ApiResponse<T>> {
  const headers = new Headers(options.headers);
  if (options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  if (authRequired) {
    const { accessToken } = getStoredTokens();
    if (accessToken) {
      headers.set('Authorization', `Bearer ${accessToken}`);
    }
  }

  const response = await fetch(path, { ...options, headers });

  if (response.status === 401 && authRequired && allowRetry) {
    const newAccessToken = await tryRefreshAccessToken();
    if (newAccessToken) {
      return apiRequest<T>(path, options, authRequired, false);
    }
  }

  const text = await response.text();
  const payload = text ? JSON.parse(text) : null;

  if (!response.ok) {
    const err = payload as ApiErrorResponse | null;
    throw new ApiError(
      err?.code ?? 'HTTP_ERROR',
      err?.message ?? 'Đã xảy ra lỗi khi kết nối máy chủ',
      response.status,
      err?.details ?? {}
    );
  }

  return payload as ApiResponse<T>;
}
