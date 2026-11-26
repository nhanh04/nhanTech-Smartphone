# API Specification — MVP & Phase 1 (`P0-08`)

> Tài liệu mô tả hợp đồng API chuẩn hóa. Khi chạy backend, tài liệu OpenAPI 3.0 tương tác được sinh tự động tại `/swagger-ui.html` và `/v3/api-docs`.

## 1. Quy ước chung
- **Base path:** `/api/v1`
- **Auth header:** `Authorization: Bearer <accessToken>`
- **Correlation header:** `X-Correlation-Id` (server tự sinh nếu client không gửi)
- **Format thành công:**
```json
{
  "success": true,
  "message": "Thành công",
  "data": {},
  "correlationId": "uuid",
  "timestamp": "2026-11-26T10:00:00Z"
}
```
- **Format lỗi:**
```json
{
  "success": false,
  "code": "INVALID_CREDENTIALS",
  "message": "Email hoặc mật khẩu không chính xác",
  "details": {},
  "path": "/api/v1/auth/login",
  "correlationId": "uuid",
  "timestamp": "2026-11-26T10:00:00Z"
}
```

## 2. Phase 1 — Authentication, RBAC & Audit

| Method | Endpoint | Quyền | Mô tả |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Public | Đăng ký tài khoản mới (`PENDING_VERIFICATION`), gửi mã OTP 6 số qua email (`UC-01`, `BR-01`) |
| `POST` | `/api/v1/auth/verify-email` | Public | Xác minh email bằng mã OTP 6 số, kích hoạt tài khoản `ACTIVE` |
| `POST` | `/api/v1/auth/resend-verification-otp` | Public | Gửi lại mã OTP xác minh (có rate-limit) |
| `POST` | `/api/v1/auth/login` | Public | Đăng nhập, trả về `accessToken` + `refreshToken` (`UC-02`) |
| `POST` | `/api/v1/auth/refresh` | Public | Làm mới `accessToken` từ `refreshToken` hợp lệ (xoay vòng token) |
| `POST` | `/api/v1/auth/logout` | Authenticated | Thu hồi phiên `refreshToken` hiện tại (`UC-02`) |
| `POST` | `/api/v1/auth/forgot-password` | Public | Gửi mã OTP đặt lại mật khẩu qua email (`UC-03`) |
| `POST` | `/api/v1/auth/reset-password` | Public | Đổi mật khẩu bằng OTP (mã dùng một lần, thu hồi mọi phiên cũ) |
| `GET` | `/api/v1/auth/me` | Authenticated | Lấy thông tin người dùng hiện tại, vai trò và quyền |
| `GET` | `/api/v1/users/me` | Authenticated | Xem hồ sơ cá nhân |
| `PUT` | `/api/v1/users/me` | Authenticated | Cập nhật thông tin hồ sơ |
| `GET` | `/api/v1/admin/users` | `USER_READ` | Danh sách người dùng (Admin/Staff có quyền) |
| `PATCH` | `/api/v1/admin/users/{id}/status` | `USER_WRITE` | Khóa / mở khóa tài khoản (chặn khóa Admin cuối cùng) |
| `PUT` | `/api/v1/admin/users/{id}/roles` | `ROLE_WRITE` | Gán vai trò cho người dùng (chặn tước quyền Admin cuối cùng) |
| `GET` | `/api/v1/admin/roles` | `ROLE_READ` | Danh sách vai trò và quyền |
| `GET` | `/api/v1/admin/audit-logs` | `AUDIT_READ` | Tra cứu nhật ký thao tác hệ thống |

## 3. Lộ trình Endpoint MVP (Phase 2–5)

- **Catalog & Inventory (Phase 2):** `/api/v1/admin/brands`, `/api/v1/admin/categories`, `/api/v1/admin/products`, `/api/v1/admin/products/{id}/variants`, `/api/v1/admin/inventory/adjust`
- **Storefront & Cart (Phase 3):** `/api/v1/products`, `/api/v1/products/{id}`, `/api/v1/cart`, `/api/v1/cart/items`, `/api/v1/users/me/addresses`
- **Orders & VNPay Payment (Phase 4):** `/api/v1/orders`, `/api/v1/orders/{id}`, `/api/v1/orders/{id}/cancel`, `/api/v1/payments/vnpay/create`, `/api/v1/payments/vnpay/ipn`
- **Operations (Phase 5):** `/api/v1/admin/orders`, `/api/v1/admin/orders/{id}/status`
