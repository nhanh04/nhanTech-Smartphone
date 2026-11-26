export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  correlationId?: string;
  timestamp: string;
}

export interface ApiErrorResponse {
  success: false;
  code: string;
  message: string;
  details?: Record<string, string>;
  path?: string;
  correlationId?: string;
  timestamp?: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type UserStatus = 'PENDING_VERIFICATION' | 'ACTIVE' | 'LOCKED';

export interface UserProfile {
  id: number;
  email: string;
  fullName: string;
  phone: string | null;
  status: UserStatus;
  emailVerified: boolean;
  roles: string[];
  permissions: string[];
  createdAt: string;
}

export interface AuthTokenResponse {
  tokenType: string;
  accessToken: string;
  accessExpiresInSeconds: number;
  refreshToken: string;
  refreshExpiresInSeconds: number;
  user: UserProfile;
}

export interface RegisterResponse {
  userId: number;
  email: string;
  status: UserStatus;
  otpExpirationMinutes: number;
}

export interface UserSummary {
  id: number;
  email: string;
  fullName: string;
  phone: string | null;
  status: UserStatus;
  emailVerified: boolean;
  lockReason: string | null;
  roles: string[];
  createdAt: string;
}

export interface RoleDto {
  id: number;
  code: string;
  name: string;
  description: string | null;
  systemRole: boolean;
  permissions: string[];
}

export interface AuditLogDto {
  id: number;
  actorUserId: number | null;
  actorEmail: string | null;
  action: string;
  targetType: string;
  targetId: string | null;
  outcome: string;
  details: string | null;
  ipAddress: string | null;
  correlationId: string | null;
  createdAt: string;
}
