# Quyết định kiến trúc & nghiệp vụ đã chốt — Phase 0

Tài liệu ghi nhận kết quả chốt **Phase 0** giữa PM và team phát triển cho dự án **nhanTech (SmartTech AI Store)**.

## 1. Bảng chốt 12 quyết định (Mục 12 – System Analysis v2)

| # | Câu hỏi | Quyết định đã chốt | Ghi chú |
|---|---|---|---|
| 1 | Guest có checkout không? | **Không** — bắt buộc đăng nhập | Giỏ hàng gắn với `User` (MVP) |
| 2 | COD, online hay cả hai? | **COD + VNPay (Sandbox)** | COD trước, tích hợp VNPay Sandbox trong Phase 4 |
| 3 | Một kho hay nhiều kho? | **Một kho**, giữ bảng `Warehouse` | Sẵn sàng mở rộng đa kho |
| 4 | Staff sửa catalog hay chỉ kho/đơn? | **Theo RBAC** Admin gán | Kiểm tra quyền ở backend |
| 5 | Đổi trả/bảo hành thuộc MVP? | **Không (đưa vào Phase 6D)** | Phase 6D chỉ làm **yêu cầu liên hệ đổi trả**; bảo hành thực hiện **trực tiếp tại cửa hàng** |
| 6 | Chatbot cho Guest hay Customer? | **Cả hai**, có rate limit | Chốt chi tiết quota khi vào Phase 7 |
| 7 | Giữ hàng bao lâu khi chờ thanh toán? | **15–30 phút** (cấu hình được) | Tự giải phóng tồn khi hết hạn |
| 8 | Đơn nào tính vào dataset SPMF? | **Đơn đã hoàn tất / giao thành công** | Loại đơn hủy & thử nghiệm (`BR-11`) |
| 9 | SPMF theo Product hay Variant? | **Product** (giai đoạn đầu) | Tránh thưa dữ liệu, mở rộng Variant sau |
| 10 | Có dùng dữ liệu giả lập cho demo? | **Có**, gắn nhãn `SIMULATED` | Hiển thị rõ trên UI Admin |
| 11 | Recommendation dùng lịch sử mua hay view/click? | **Chỉ lịch sử mua** ở giai đoạn đầu | Mở rộng hành vi click/view sau |
| 12 | Ai duyệt luật/mẫu trước khi bật? | **Admin** (`UC-31`, `BR-17`) | Luật chưa duyệt không lên storefront |

## 2. Tech Stack đã chốt (`P0-02`)

- **Kiến trúc:** Modular Monolith (`Spring Modulith` + ArchUnit chặn import chéo giữa `internal` của các module).
- **Backend:** Java 21, Spring Boot 3.4.x, Maven, Spring Security (JWT Access + Refresh Token lưu DB để thu hồi), Spring Data JPA, Flyway, SpringDoc OpenAPI.
- **AI (Phase 7):** Spring AI + PostgreSQL `pgvector`.
- **Data Mining (Phase 8):** SPMF (`.jar`) chạy nền qua `SPMFAdapter`.
- **Frontend:** React + TypeScript + Vite + Tailwind CSS (`pnpm`), giao diện **Tiếng Việt**.
- **Hạ tầng local:** Docker Desktop (`pgvector/pgvector:pg16` + `Mailpit` cho SMTP/OTP dev).
- **Chính sách xác minh đăng ký:** Bắt buộc xác minh email qua **mã OTP 6 chữ số** (hiệu lực 10 phút, dùng 1 lần, có rate-limit chống brute-force).
