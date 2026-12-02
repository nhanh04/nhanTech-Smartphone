import type { ApiErrorResponse, ApiResponse } from '../types/auth';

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

export async function apiRequest<T>(
  path: string,
  options: RequestInit = {},
  _authRequired = true
): Promise<ApiResponse<T>> {
  const headers = new Headers(options.headers);
  if (options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(path, {
    ...options,
    headers,
    credentials: 'include',
  });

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

export async function apiUpload<T>(path: string, formData: FormData): Promise<ApiResponse<T>> {
  const response = await fetch(path, {
    method: 'POST',
    body: formData,
    credentials: 'include',
  });

  const text = await response.text();
  const payload = text ? JSON.parse(text) : null;

  if (!response.ok) {
    const err = payload as ApiErrorResponse | null;
    throw new ApiError(
      err?.code ?? 'HTTP_ERROR',
      err?.message ?? 'Không thể tải tệp lên máy chủ',
      response.status,
      err?.details ?? {}
    );
  }

  return payload as ApiResponse<T>;
}
