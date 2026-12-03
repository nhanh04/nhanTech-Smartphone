# API Specification — MVP & Phase 1 (`P0-08`)

> Tài liệu mô tả hợp đồng API chuẩn hóa. Khi chạy backend, tài liệu OpenAPI 3.0 tương tác được sinh tự động tại `/swagger-ui.html` và `/v3/api-docs`.

## 1. Quy ước chung
- **Base path:** `/api/v1`
- **Auth cookie:** `NHANTECH_SESSION` (`HttpOnly`, `SameSite=Lax`, `Path=/`, lưu hash phiên trong PostgreSQL `user_sessions`)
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
| `POST` | `/api/v1/auth/login` | Public | Đăng nhập, cấp HTTP-only Session Cookie (`NHANTECH_SESSION`) (`UC-02`) |
| `POST` | `/api/v1/auth/logout` | Public/Session | Thu hồi phiên trong DB và xóa cookie phiên hiện tại (`UC-02`) |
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

## 3. Endpoint MVP hoàn chỉnh (Phase 2–5)

| Nhóm | Method & Endpoint | Quyền | Mô tả |
|---|---|---|---|
| **Catalog & Inventory** | `GET/POST/PUT /api/v1/admin/brands`, `/categories`, `/products` | `CATALOG_READ/WRITE` | Quản trị thương hiệu, danh mục, sản phẩm & ảnh |
| **Variants & Stock** | `POST /api/v1/admin/products/{id}/variants`, `POST /api/v1/admin/inventory/adjust` | `CATALOG_WRITE`, `INVENTORY_WRITE` | Biến thể, tồn kho (`INBOUND`/`OUTBOUND`/`ADJUSTMENT`) & lịch sử biến động |
| **Storefront & Cart** | `GET /api/v1/products`, `/products/{id}`, `GET/POST/PUT/DELETE /api/v1/cart/**`, `/users/me/addresses/**` | Public / Customer | Tìm kiếm, lọc, giỏ hàng và sổ địa chỉ (hỗ trợ tọa độ GPS) |
| **Orders & VNPay** | `POST /api/v1/orders`, `GET /api/v1/orders/**`, `POST /api/v1/orders/{id}/cancel`, `POST /api/v1/payments/vnpay/create`, `POST/GET /api/v1/payments/vnpay/ipn` | Customer / Public IPN | Checkout có `Idempotency-Key`, giữ hàng 15 phút, thanh toán VNPay Sandbox & IPN idempotent |
| **Admin Orders (P5)** | `GET /api/v1/admin/orders`, `GET /api/v1/admin/orders/{id}`, `PATCH /api/v1/admin/orders/{id}/status` | `ORDER_READ` / `ORDER_WRITE` | Hàng đợi đơn, lọc trạng thái/từ khóa, state machine, xác minh VNPay, trừ kho thật `DEDUCT_RESERVED`, nhập mã vận đơn |
| **Users & RBAC (P5)** | `GET/POST /api/v1/admin/users`, `GET /api/v1/admin/users/{id}`, `PUT /api/v1/admin/roles/{id}/permissions`, `GET /api/v1/admin/permissions` | `USER_READ/WRITE`, `ROLE_READ/WRITE` | Tạo nhân viên, phân quyền chi tiết theo vai trò, khóa/mở khóa (thu hồi session tức thì) |
