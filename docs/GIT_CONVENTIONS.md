# Quy ước Git, Review & Chuẩn chung (`P0-03`, `P0-10`)

## 1. Quy ước nhánh (Branching)
- `main`: mã nguồn ổn định đã qua nghiệm thu từng milestone (`M1`..`M9`).
- `develop`: nhánh tích hợp đang phát triển.
- `feat/<task-id>-<short-desc>`: nhánh tính năng (ví dụ: `feat/P1-02-register-otp`).
- `fix/<task-id>-<short-desc>`: nhánh sửa lỗi.

## 2. Quy ước Commit (Conventional Commits)
- `feat(auth): implement email OTP verification (P1-02)`
- `fix(order): prevent concurrent oversell (P4-03)`
- `test(rbac): verify TC-03 and TC-12 access checks (P1-10)`
- `docs(api): update OpenAPI specification`

## 3. Quy tắc Modular Monolith (`P0-05`)
1. Mỗi module đặt tại `com.nhantech.store.<module>`.
2. Chi tiết nội bộ (Entity, Repository, Impl) đặt trong `<module>.internal`.
3. Module khác **chỉ được gọi** service/DTO/event công khai ở package gốc `<module>`, tuyệt đối không truy cập repository nội bộ của module khác.
4. Quy tắc này được kiểm tra tự động bằng **Spring Modulith / ArchUnit test** trong mỗi lần chạy `mvn test`.

## 4. Chuẩn API & Logging (`P0-10`)
- Mọi response trả về cấu trúc thống nhất `ApiResponse<T>` (`success`, `message`, `data`, `correlationId`, `timestamp`).
- Lỗi trả về `ErrorResponse` (`code`, `message`, `details`, `path`, `correlationId`, `timestamp`), không lộ stacktrace/secret/PII.
- Mỗi request được gắn `X-Correlation-Id` qua filter để truy vết log xuyên suốt.
- Mọi danh sách dùng chuẩn phân trang `PageResponse<T>` (`items`, `page`, `size`, `totalElements`, `totalPages`).

## 5. Quy tắc Review PR
- Mọi PR đều phải pass CI (`mvn test`, `pnpm build`).
- **Phase 4 (Checkout / Order / Payment):** bắt buộc tối thiểu 2 người review.
