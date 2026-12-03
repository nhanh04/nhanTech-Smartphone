# Hướng dẫn Cài đặt, Vận hành & Kịch bản Demo MVP (`P5-09`)

Tài liệu này dùng cho kiểm thử UAT, vận hành thử nghiệm và demo hoàn chỉnh hệ thống **nhanTech — SmartTech AI Store (MVP: Phase 0 → Phase 5)**.

---

## 1. Yêu cầu môi trường
- **Java:** JDK 21 (`JAVA_HOME` trỏ tới `C:\Program Files\Java\jdk-21`)
- **Maven:** Apache Maven 3.9+
- **Node.js & pnpm:** Node 20+ và `pnpm`
- **Docker Desktop:** chạy PostgreSQL 16 (`pgvector/pgvector:pg16`) và Mailpit

---

## 2. Cài đặt & Khởi chạy Local

### Bước 1: Tạo file biến môi trường và bật Docker
```powershell
cd e:\Nhantech_Mobile
Copy-Item .env.example .env
docker compose up -d
```
Kiểm tra dịch vụ hạ tầng:
- **PostgreSQL:** `localhost:5432` (`db=nhantech`, `user=nhantech`)
- **Mailpit Web UI (xem OTP & email xác nhận đơn):** `http://localhost:8025`

### Bước 2: Chạy Backend (Spring Boot)
```powershell
cd e:\Nhantech_Mobile\backend
mvn spring-boot:run
```
Khi khởi động lần đầu:
- Flyway tự động chạy migration `V1` → `V7`.
- `AdminSeedRunner` tự tạo tài khoản Admin mặc định (`admin@nhantech.vn` / `Admin@123456`).
- `DemoCatalogSeedRunner` tự seed 15 sản phẩm mẫu kèm ảnh tại `/demo-products/*.jpg` và tồn kho ban đầu.
- Swagger UI sẵn sàng tại `http://localhost:8080/swagger-ui.html`.

### Bước 3: Chạy Frontend (React + Vite)
```powershell
cd e:\Nhantech_Mobile\frontend
pnpm install
pnpm dev
```
Truy cập ứng dụng tại `http://localhost:5173`.

---

## 3. Kiểm thử tự động (Regression Suite)
```powershell
# Backend (Module boundaries + Phase 1..5 Integration Tests)
mvn -f e:\Nhantech_Mobile\backend\pom.xml test

# Frontend (TypeScript check + Production Vite build)
pnpm --dir e:\Nhantech_Mobile\frontend run lint
pnpm --dir e:\Nhantech_Mobile\frontend run build
```

---

## 4. Kịch bản Demo & Nghiệm thu MVP (UAT End-to-End)

### Luồng A: Khách hàng đăng ký, duyệt sản phẩm & đặt hàng (`Phase 1, 3, 4`)
1. Vào `/dang-ky` đăng ký tài khoản mới -> mở Mailpit `http://localhost:8025` lấy mã OTP 6 số -> nhập tại `/xac-minh-email`.
2. Đăng nhập tại `/dang-nhap` (cấp cookie session `NHANTECH_SESSION`).
3. Tại `/` và `/san-pham`, lọc theo danh mục/hãng/khoảng giá, xem chi tiết 15 sản phẩm mẫu có ảnh và tồn kho khả dụng -> thêm vào giỏ (`/gio-hang`).
4. Vào `/tai-khoan` hoặc ngay trên `/checkout` bấm **Lấy địa chỉ hiện tại** để mở popup Google Maps thu nhỏ, nhập thêm số nhà và lưu địa chỉ.
5. Tạo đơn hàng **COD** (và/hoặc **VNPay Sandbox** kèm nút *Mô phỏng IPN Thành công*) -> kiểm tra email xác nhận đơn tại Mailpit.

### Luồng B: Nhân viên / Admin xử lý đơn hàng & xuất kho thật (`Phase 5 — UC-16, BR-10`)
1. Đăng nhập Admin (`admin@nhantech.vn` / `Admin@123456`) và vào `/admin/orders`.
2. Lọc tìm đơn vừa đặt -> mở **Chi tiết**:
   - Nếu là đơn **VNPay chưa `PAID`**, hệ thống chặn không cho xác nhận (`PAYMENT_INVALID_STATE`).
   - Với đơn hợp lệ: `PENDING` → `CONFIRMED` → `PROCESSING`.
   - Khi chuyển `PROCESSING` → `SHIPPED`, nhập **Mã vận đơn** (VD: `GHN-2026-001`) và **Đơn vị vận chuyển** -> hệ thống thực hiện `commitReservedStock`, trừ tồn kho thật (`on_hand` và `reserved`) và ghi biến động `DEDUCT_RESERVED` trong `/admin/inventory`.
   - Tiếp tục chuyển `DELIVERED` (đơn COD tự động cập nhật `paymentStatus = PAID`) → `COMPLETED`.
3. Kiểm tra lại trang `/don-hang/:id` phía khách hàng: thấy mã vận đơn và toàn bộ timeline lịch sử trạng thái.

### Luồng C: Quản trị Nhân viên, Phân quyền RBAC & Khóa tài khoản (`Phase 5 — UC-18, UC-19, TC-03, TC-12`)
1. Vào `/admin` → tab **Người dùng & Nhân viên**: bấm **Tạo nhân viên / tài khoản**, gán vai trò `STAFF`.
2. Vào tab **Tổng quan RBAC**: chỉnh quyền của `STAFF` (ví dụ tạm bỏ `ORDER_WRITE`) -> đăng nhập bằng tài khoản `STAFF` kiểm tra bị chặn `403` khi thao tác đơn và có log `ACCESS_DENIED` ở tab **Nhật ký Audit**.
3. Khóa tài khoản nhân viên kèm lý do -> phiên đăng nhập hiện tại của nhân viên bị thu hồi ngay lập tức (`401`) và không thể đăng nhập lại (`ACCOUNT_LOCKED`).
4. Thử khóa hoặc gỡ quyền `ADMIN` cuối cùng -> hệ thống chặn với mã `LAST_ADMIN_PROTECTED`.
