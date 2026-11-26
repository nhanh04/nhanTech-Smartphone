# nhanTech (SmartTech AI Store) — Kế hoạch phát triển từng bước

**Phiên bản:** 1.0
**Căn cứ:** `SmartTech_AI_Store_System_Analysis_v2.md` (Modular Monolith, 34 Use Case, 20 Business Rule, 20 Test Case)
**Mục đích:** Chia hệ thống thành các giai đoạn, task có mã, phụ thuộc và tiêu chí hoàn thành để dễ phân công và theo dõi tiến độ.

> **Lưu ý khi dùng tài liệu này**
> - Mọi con số về thời gian chỉ là **ước lượng tham khảo** cho team nhỏ (2–4 người). Hãy điều chỉnh sau khi chốt quy mô team và tech stack.
> - Các "đề xuất mặc định" ở Phase 0 là gợi ý để không bị kẹt, **team vẫn cần xác nhận** (đây là các câu hỏi mở ở mục 12 của tài liệu phân tích).
> - Cột **Owner** và **Trạng thái** được để trống/`TODO` để bạn điền khi phân công.

---

## 1. Tổng quan lộ trình

### 1.1 Các giai đoạn

| Phase | Tên | Nội dung chính | Use Case | Ước lượng* |
|---|---|---|---|---|
| 0 | Khởi động & chốt quyết định | Chốt 12 câu hỏi mở, tech stack, repo, CI, backlog, API/UI spec | — | 1 tuần |
| 1 | Nền tảng & Tài khoản | DB nền, đăng ký/đăng nhập, phân quyền, audit log | UC-01, 02, 03 | 1–2 tuần |
| 2 | Catalog & Tồn kho | Sản phẩm, biến thể, ảnh, kho, Admin cơ bản | UC-13, 14, 15 | 2 tuần |
| 3 | Storefront | Duyệt, tìm kiếm, chi tiết, giỏ hàng, hồ sơ/địa chỉ | UC-04–08 | 2 tuần |
| 4 | Checkout – Đơn hàng – Thanh toán | Giữ hàng, tạo đơn, COD, online + webhook, theo dõi/hủy đơn | UC-09, 10, 11, 12 | 3 tuần |
| 5 | Vận hành & hoàn thiện MVP | Xử lý đơn, quản lý người dùng/nhân viên, hardening, UAT | UC-16, 18, 19 | 1–2 tuần |
| **MVP** | **Mốc bàn giao bản bán hàng đầu tiên** | | | **≈ 10–12 tuần** |
| 6 | P2 – Mở rộng thương mại | Vận chuyển, khuyến mãi, đánh giá, đổi trả/bảo hành, báo cáo, backup | UC-17, 20, 21, 22, 32, 34 | 4–5 tuần |
| 7 | AI | Chatbot, so sánh, RAG, semantic search | UC-23–26 | 4 tuần |
| 8 | Data Mining / SPMF & Recommendation | Pipeline dữ liệu, SPMF, luật/mẫu, duyệt, gợi ý | UC-27–31, 33 (+32 phần hành vi) | 4–5 tuần |
| 9 | Nghiệm thu & bàn giao | Test toàn hệ thống, tài liệu, demo | — | 1–2 tuần |

\* Phase 6, 7, 8 có thể chạy **song song** sau MVP nếu đủ người (xem 1.2).

### 1.2 Sơ đồ phụ thuộc giữa các phase

```mermaid
flowchart LR
  P0[Phase 0\nKhởi động] --> P1[Phase 1\nTài khoản & RBAC]
  P1 --> P2[Phase 2\nCatalog & Kho]
  P2 --> P3[Phase 3\nStorefront & Giỏ]
  P3 --> P4[Phase 4\nCheckout/Order/Payment]
  P4 --> P5[Phase 5\nVận hành MVP]
  P5 --> MVP{{MVP}}
  MVP --> P6[Phase 6\nP2 mở rộng]
  P2 --> P7[Phase 7\nAI]
  P4 --> P8[Phase 8\nSPMF & Recommendation]
  P7 -.có thể song song.- P8
  P6 --> P9[Phase 9\nNghiệm thu]
  P7 --> P9
  P8 --> P9
```

**Điểm có thể làm sớm/song song (để rút ngắn thời gian):**
- Dựng **POC SPMF** (chạy thủ công với dữ liệu mẫu, xác nhận input/output, kiểm tra giấy phép) ngay sau Phase 2 — xem task `P8-01`, `P8-02`.
- Frontend có thể làm song song với backend nếu chốt API contract (Phase 0, task `P0-08`).
- Phase 7 (AI) chỉ cần Catalog + Inventory, không cần chờ Phase 4–5.

### 1.3 Milestone và cổng kiểm soát (gate)

| Mốc | Điều kiện đạt (exit criteria) |
|---|---|
| **M0** — Sẵn sàng code | 12 quyết định đã chốt; repo + CI chạy; backlog tách xong; API spec MVP có bản đầu |
| **M1** — Nền tảng | Đăng ký/đăng nhập/đặt lại mật khẩu chạy; RBAC chặn đúng; TC-01, 02, 03 đạt |
| **M2** — Catalog & Kho | Staff/Admin quản lý được sản phẩm–biến thể–tồn; không tồn âm; mọi thay đổi kho có lịch sử |
| **M3** — Mua sắm được | Khách duyệt, tìm, thêm giỏ, quản lý địa chỉ trên giao diện thật |
| **M4** — Đặt hàng & thanh toán | Tạo đơn + COD + online sandbox; TC-04 → TC-09 đạt; không bán vượt tồn |
| **M5 — MVP** | Staff xử lý đơn từ đầu đến cuối; Admin quản lý người dùng/vai trò; UAT đạt; có hướng dẫn cài đặt/demo |
| **M6** — P2 | Từng nhóm P2 nghiệm thu độc lập (xem Phase 6) |
| **M7** — AI | TC-10, TC-11 đạt; AI lỗi không ảnh hưởng mua hàng |
| **M8** — SPMF | TC-13 → TC-20 đạt; luật chỉ lên website sau khi Admin duyệt |
| **M9** — Bàn giao | Hoàn tất checklist mục 13 của tài liệu phân tích |

> **Quy tắc gate:** không bắt đầu phase kế tiếp trên cùng luồng phụ thuộc khi milestone trước chưa đạt, trừ các mục đã đánh dấu "có thể song song".

---

## 2. Quy ước dùng chung

### 2.1 Cỡ task (thay cho ước lượng giờ chính xác)

| Cỡ | Quy mô | Ghi chú |
|---|---|---|
| S | ≤ 2 ngày | |
| M | 3–5 ngày | |
| L | 6–10 ngày | Nên xem xét tách nhỏ |
| XL | > 10 ngày | **Bắt buộc tách** trước khi nhận |

### 2.2 Cấu trúc bảng task

`ID | Task | Liên quan (UC/BR) | Phụ thuộc | Cỡ | Owner | Trạng thái`

- Trạng thái: `TODO` → `DOING` → `REVIEW` → `TEST` → `DONE` (hoặc `BLOCKED`).
- Mã task: `P<phase>-<số>`; task con có thể thêm hậu tố `a, b, c`.

### 2.3 Definition of Ready (được nhận làm)
- [ ] Có mô tả rõ, gắn UC/BR liên quan
- [ ] Có Acceptance Criteria dạng kiểm tra được
- [ ] Đã rõ phụ thuộc, đã có Owner và cỡ ≤ L
- [ ] API/UI liên quan đã có spec (hoặc nằm trong chính task)

### 2.4 Definition of Done (được coi là xong)
- [ ] Code đã merge qua Pull Request có review
- [ ] Có test tự động cho logic nghiệp vụ chính (và test phân quyền nếu là API nhạy cảm)
- [ ] Kiểm tra quyền ở **backend** (không chỉ ẩn nút trên giao diện)
- [ ] Không lộ secret/PII trong code, log, response
- [ ] Cập nhật API spec/tài liệu nếu thay đổi contract
- [ ] Demo được trên môi trường test

### 2.5 Nguyên tắc kiến trúc phải giữ ở mọi phase (trích từ tài liệu phân tích)
1. Module chỉ gọi nhau qua service/interface công khai hoặc event; **không truy cập repository nội bộ của module khác**.
2. Tránh phụ thuộc vòng tròn.
3. Phát event cho thay đổi quan trọng: `OrderPaid`, `OrderCancelled`, `InventoryAdjusted`.
4. **AI/SPMF lỗi không được làm dừng catalog/giỏ/checkout** (BR-20).
5. Trạng thái **đơn** và trạng thái **thanh toán** quản lý độc lập (BR-19).

---

## 3. Phase 0 — Khởi động & chốt quyết định

**Mục tiêu:** Không phải code nghiệp vụ; chỉ để những phase sau không bị đổi hướng giữa chừng.

### 3.1 Bảng chốt quyết định (mục 12 tài liệu phân tích)

| # | Câu hỏi | Đề xuất mặc định (cần team xác nhận) | Phải chốt trước |
|---|---|---|---|
| 1 | Guest có checkout không? | Bắt buộc đăng nhập — giỏ hàng gắn với User, đơn giản hơn cho MVP | Phase 3 |
| 2 | COD, online hay cả hai? | COD trước, sau đó 1 cổng online (sandbox) trong cùng Phase 4 | Phase 4 |
| 3 | Một kho hay nhiều kho? | Một kho, nhưng giữ bảng `Warehouse` để mở rộng sau | Phase 2 |
| 4 | Staff sửa catalog hay chỉ kho/đơn? | Theo quyền (RBAC) được Admin gán, không cứng theo vai trò | Phase 1 |
| 5 | Đổi trả/bảo hành có thuộc MVP? | Không — đưa vào P2 (Phase 6) | Phase 0 |
| 6 | Chatbot cho Guest hay chỉ Customer? | Cả hai, có giới hạn tần suất; chốt lại ở Phase 7 | Phase 7 |
| 7 | Giữ hàng bao lâu khi chờ thanh toán? | Một khoảng ngắn cấu hình được (vd. 15–30 phút) | Phase 4 |
| 8 | Đơn nào được tính vào dataset SPMF? | Chỉ đơn đã hoàn tất/giao thành công; loại hủy, thử nghiệm (BR-11) | Phase 8 |
| 9 | SPMF phân tích theo Product hay Variant? | Product (đỡ thưa dữ liệu); có thể thêm Variant sau | Phase 8 |
| 10 | Có dùng dữ liệu giả lập cho demo? | Có, nhưng phải gắn nhãn `SIMULATED` rõ ràng, không trình bày như dữ liệu thật | Phase 8 |
| 11 | Recommendation dùng lịch sử mua hay cả view/click? | Giai đoạn đầu chỉ lịch sử mua; view/click để sau | Phase 8 |
| 12 | Ai duyệt luật/mẫu trước khi bật? | Admin (UC-31, BR-17) | Phase 8 |

### 3.2 Task

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P0-01 | Họp chốt các quyết định ở bảng 3.1 (ít nhất #1–5 và #7 trước khi vào Phase 1–4) | Mục 12 | — | S | — | TODO |
| P0-02 | Chốt tech stack: backend, frontend, DB, ORM/migration, job queue/scheduler, lưu trữ ảnh, email | — | P0-01 | M | — | TODO |
| P0-03 | Khởi tạo repo, quy ước Git (branch, commit, PR, review checklist) | Mục 13 | P0-02 | S | — | TODO |
| P0-04 | Dựng môi trường dev/test (vd. docker compose cho DB), `.env.example`, quản lý secret | NFR Bảo mật | P0-02 | S | — | TODO |
| P0-05 | Dựng khung Modular Monolith: thư mục theo module (mục 6.1) + quy tắc chặn import chéo (lint/test kiến trúc) | 6.2 | P0-02 | M | — | TODO |
| P0-06 | CI cơ bản: lint, test, build trên mỗi PR | — | P0-03 | S | — | TODO |
| P0-07 | Tách 34 Use Case thành Epic/Story/Task trên board (dùng các bảng task dưới đây làm khung) | Mục 13 | P0-01 | M | — | TODO |
| P0-08 | API Specification (OpenAPI) cho MVP: request/response, quyền, phân trang, mã lỗi | Mục 10 | P0-02 | L | — | TODO |
| P0-09 | UI Specification/wireframe cho storefront + Admin MVP | — | P0-01 | L | — | TODO |
| P0-10 | Chuẩn chung: định dạng lỗi, phân trang, logging, correlation ID | NFR Bảo trì | P0-02 | S | — | TODO |

**Deliverable (M0):** repo + CI chạy, backlog đầy đủ, API spec MVP bản đầu, bảng quyết định đã được xác nhận.

---

## 4. Phase 1 — Nền tảng & Tài khoản

**Module:** Authentication, User & Access, Audit
**Use Case:** UC-01, UC-02, UC-03 (+ nền cho UC-18, UC-19)
**Business Rule:** BR-01, BR-09
**Test Case:** TC-01, TC-02, TC-03, TC-12

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P1-01 | Schema + migration: User, Role, Permission, Address | Domain Model | P0-05 | M | — | TODO |
| P1-02 | Đăng ký: validate dữ liệu, email duy nhất, băm mật khẩu, (xác minh email nếu chính sách yêu cầu) | UC-01, BR-01 | P1-01 | M | — | TODO |
| P1-03 | Đăng nhập/đăng xuất: xác thực, kiểm tra tài khoản khóa/chưa xác minh, cấp và thu hồi phiên | UC-02 | P1-01 | M | — | TODO |
| P1-04 | Quên/đặt lại mật khẩu: mã dùng một lần, có hạn, không tái sử dụng | UC-03 | P1-03 | M | — | TODO |
| P1-05 | RBAC: vai trò Customer/Staff/Admin, middleware/guard kiểm quyền ở backend | BR-09 | P1-03 | M | — | TODO |
| P1-06 | Audit log dùng chung (ai – làm gì – lúc nào – đối tượng) để mọi module sau tái sử dụng | UC-13, 18, 19 | P1-05 | M | — | TODO |
| P1-07 | Seed tài khoản Admin đầu tiên; chặn thao tác làm mất **Admin cuối cùng** | UC-18, 19 | P1-05 | S | — | TODO |
| P1-08 | Chống brute-force: giới hạn tần suất đăng nhập/đặt lại mật khẩu | NFR Bảo mật | P1-03 | S | — | TODO |
| P1-09 | Frontend: khung storefront + khung Admin, trang đăng ký/đăng nhập/quên mật khẩu | UC-01–03 | P0-09, P1-03 | M | — | TODO |
| P1-10 | Test: email trùng, sai mật khẩu, Guest gọi API Admin, Staff ngoài quyền | TC-01, 02, 03, 12 | P1-05 | M | — | TODO |

**Definition of Done phase:** đạt M1.

---

## 5. Phase 2 — Catalog & Tồn kho

**Module:** Catalog, Inventory
**Use Case:** UC-13, UC-14, UC-15
**Business Rule:** BR-02, BR-03, BR-10
**Test Case liên quan:** TC-12 (quyền Staff), kiểm thử SKU trùng/tồn âm

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P2-01 | Schema: Brand, Category, Product, ProductVariant, ProductImage | Domain Model | P1-01 | M | — | TODO |
| P2-02 | CRUD Brand và Category (kiểm tra tên/slug trùng) | UC-13 | P2-01, P1-05 | M | — | TODO |
| P2-03 | CRUD Product: tạo/sửa/ẩn, trạng thái công khai/ngừng kinh doanh | UC-13 | P2-02 | M | — | TODO |
| P2-04 | Quản lý ProductVariant: SKU duy nhất, thuộc tính; **ngừng bán thay vì xóa** nếu đã bị đơn cũ tham chiếu | UC-14, BR-02 | P2-03 | M | — | TODO |
| P2-05 | Upload và quản lý hình ảnh sản phẩm | UC-14 | P2-03 | M | — | TODO |
| P2-06 | Schema: Warehouse, Inventory, StockMovement | Domain Model | P2-01 | S | — | TODO |
| P2-07 | Nhập/xuất/điều chỉnh tồn: bắt buộc số lượng + lý do, không cho tồn âm, ghi StockMovement | UC-15, BR-10 | P2-06 | M | — | TODO |
| P2-08 | Khái niệm "số lượng có thể bán" = tồn thực − đang giữ; công bố qua service công khai của Inventory | BR-03 | P2-07 | S | — | TODO |
| P2-09 | Ghi audit log cho mọi thay đổi catalog/kho; phát event `InventoryAdjusted` | UC-13, 15 | P1-06, P2-07 | S | — | TODO |
| P2-10 | Admin UI: quản lý catalog, biến thể, ảnh, kho | UC-13–15 | P2-03…P2-07 | L | — | TODO |
| P2-11 | Seed dữ liệu mẫu (vài chục sản phẩm, nhiều biến thể) cho dev/demo | — | P2-04 | S | — | TODO |
| P2-12 | Test: SKU trùng, tồn âm, Staff thao tác ngoài quyền, sản phẩm ngừng bán | TC-12 | P2-10 | M | — | TODO |

**Definition of Done phase:** đạt M2.

---

## 6. Phase 3 — Storefront

**Module:** Catalog (đọc), Cart, User (hồ sơ/địa chỉ)
**Use Case:** UC-04, 05, 06, 07, 08
**Business Rule:** BR-08

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P3-01 | API danh sách sản phẩm: chỉ sản phẩm đang công khai, phân trang, sắp xếp | UC-04 | P2-03 | M | — | TODO |
| P3-02 | Lọc theo danh mục, thương hiệu, khoảng giá, tình trạng, thuộc tính | UC-05 | P3-01 | M | — | TODO |
| P3-03 | Tìm kiếm từ khóa (kiểm tra index DB; **chưa phải** semantic search) | UC-05 | P3-01 | M | — | TODO |
| P3-04 | API chi tiết sản phẩm: mô tả, ảnh, thông số, biến thể, giá, tình trạng tồn | UC-06 | P2-08 | M | — | TODO |
| P3-05 | Schema + API giỏ hàng: thêm/sửa/xóa, kiểm tra biến thể hợp lệ và còn bán, tạm tính | UC-07 | P3-04 | M | — | TODO |
| P3-06 | Hồ sơ và địa chỉ: xem/sửa, thêm/sửa/xóa, địa chỉ mặc định | UC-08 | P1-01 | M | — | TODO |
| P3-07 | Frontend: trang danh mục, danh sách + bộ lọc, trang tìm kiếm | UC-04, 05 | P3-02, P3-03 | L | — | TODO |
| P3-08 | Frontend: trang chi tiết (chọn biến thể), giỏ hàng, hồ sơ/địa chỉ | UC-06–08 | P3-04…P3-06 | L | — | TODO |
| P3-09 | Test: sản phẩm ngừng bán không hiện/không thêm được vào giỏ; giá trong giỏ chỉ là tạm tính | UC-07 | P3-05 | S | — | TODO |

**Lưu ý thiết kế:** thiết kế địa chỉ sao cho đơn hàng sau này lưu **snapshot** địa chỉ (UC-08 ngoại lệ), không tham chiếu trực tiếp bản ghi có thể bị sửa.

**Definition of Done phase:** đạt M3.

---

## 7. Phase 4 — Checkout, Đơn hàng, Thanh toán

> **Đây là phase rủi ro cao nhất của MVP** (tiền, tồn kho, đồng thời). Nên có ít nhất 2 người review mọi PR thuộc phase này và viết test song song với code.

**Module:** Order, Payment, Inventory (giữ hàng)
**Use Case:** UC-09, 10, 11, 12 (phần MVP)
**Business Rule:** BR-03, 04, 05, 06, 07, 08, 19
**Test Case:** TC-04, 05, 06, 07, 08, 09

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P4-01 | Chốt state machine đơn (mục 5.6) và trạng thái thanh toán **tách riêng** | BR-19 | P3-05 | S | — | TODO |
| P4-02 | Schema: Order, OrderItem (snapshot tên, SKU, giá, địa chỉ), Payment | BR-05 | P4-01 | M | — | TODO |
| P4-03 | Cơ chế giữ hàng + giải phóng khi hết hạn; chống bán vượt tồn khi hai người cùng mua món cuối (khóa/transaction) | BR-03, TC-07 | P2-08 | L | — | TODO |
| P4-04 | Checkout service: backend **tính lại** giá, phí giao, tổng tiền (MVP: chưa có khuyến mãi, phí giao cố định/theo bảng đơn giản) | UC-09, BR-04, TC-06 | P4-02, P4-03 | L | — | TODO |
| P4-05 | API tạo đơn `POST /orders` có idempotency key (chống bấm đúp) | UC-09 | P4-04 | M | — | TODO |
| P4-06 | Luồng COD: đơn Pending, chờ thu tiền | UC-09, 10 | P4-05 | S | — | TODO |
| P4-07 | Payment module: tạo yêu cầu thanh toán với provider (sandbox), trả URL thanh toán | UC-10 | P4-05 | L | — | TODO |
| P4-08 | Webhook: xác minh chữ ký, mã giao dịch, số tiền; **idempotent** (không ghi nhận 2 lần); redirect trình duyệt không được coi là bằng chứng thanh toán | BR-06, 07, TC-08, 09 | P4-07 | L | — | TODO |
| P4-09 | Job hết hạn: đơn chờ thanh toán quá hạn → hủy và trả lại hàng đang giữ | BR-03 | P4-03 | M | — | TODO |
| P4-10 | Lịch sử/chi tiết đơn cho Customer, **kiểm tra quyền sở hữu** | UC-11, BR-08, TC-04 | P4-02 | M | — | TODO |
| P4-11 | Hủy đơn theo điều kiện (MVP: khi chưa bàn giao vận chuyển); nếu đã thanh toán thì ghi nhận yêu cầu hoàn tiền (xử lý hoàn tiền tự động có thể để P2) | UC-12 | P4-08 | M | — | TODO |
| P4-12 | Gửi xác nhận đơn (email/thông báo) | UC-09 | P4-05 | S | — | TODO |
| P4-13 | Frontend: checkout (địa chỉ, giao hàng, thanh toán), trang kết quả, lịch sử đơn | UC-09–11 | P4-05…P4-10 | L | — | TODO |
| P4-14 | Test tích hợp + **test đồng thời** (race condition) cho giữ hàng; test webhook lặp/sai chữ ký | TC-04…09 | P4-03, P4-08 | L | — | TODO |

**Thứ tự gợi ý trong phase:** P4-01 → 02 → 03 → 04 → 05 → 06 (COD chạy được trước) → 07 → 08 → 09–12 → 13 → 14 (viết test xuyên suốt, không để dồn cuối).

**Definition of Done phase:** đạt M4.

---

## 8. Phase 5 — Vận hành & hoàn thiện MVP

**Module:** Order (Admin), User & Access (Admin)
**Use Case:** UC-16, 18, 19
**Business Rule:** BR-09, BR-10
**Test Case:** TC-03, TC-12 (hồi quy)

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P5-01 | Admin: hàng đợi đơn, lọc theo trạng thái, xem chi tiết | UC-16 | P4-10 | M | — | TODO |
| P5-02 | Cập nhật trạng thái đơn theo đúng state machine (xác nhận → chuẩn bị → bàn giao → giao xong → hoàn tất); lưu lịch sử | UC-16 | P5-01 | M | — | TODO |
| P5-03 | Xác minh thanh toán/tồn trước khi xác nhận; trừ kho thật theo chính sách đã chốt; MVP nhập mã vận đơn thủ công | UC-16, BR-10 | P5-02 | M | — | TODO |
| P5-04 | Quản lý người dùng: tìm, xem, khóa/mở khóa kèm lý do, ghi log | UC-18 | P1-06 | M | — | TODO |
| P5-05 | Quản lý nhân viên, vai trò, quyền; chặn tự tước quyền Admin cuối cùng | UC-19 | P1-05 | M | — | TODO |
| P5-06 | Hardening bảo mật: rà soát CORS, validate đầu vào, secret, rate limit, header bảo mật | NFR Bảo mật | Phase 4 | M | — | TODO |
| P5-07 | Hiệu năng cơ bản: index DB, phân trang mọi danh sách, kiểm tra truy vấn chậm | NFR Hiệu năng | Phase 4 | M | — | TODO |
| P5-08 | Hồi quy toàn bộ luồng mua hàng → UAT với dữ liệu mẫu → sửa lỗi | — | P5-01…P5-07 | L | — | TODO |
| P5-09 | Tài liệu cài đặt, vận hành, kịch bản demo MVP | Mục 13 | P5-08 | M | — | TODO |

**Definition of Done phase:** đạt M5 = **MVP**.

---

## 9. Phase 6 — P2: Mở rộng thương mại

Các nhóm dưới đây **độc lập tương đối**, có thể giao cho từng người/cặp và nghiệm thu riêng. Thứ tự ưu tiên gợi ý: **6B → 6A → 6D → 6C → 6E → 6F**.

### 6A. Vận chuyển (UC-17)
| ID | Task | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|
| P6A-01 | Schema Shipment; adapter Shipping Provider (bắt đầu bằng mock) | P5-03 | M | — | TODO |
| P6A-02 | Tạo yêu cầu giao, nhận mã vận đơn, xử lý API lỗi/địa chỉ sai | P6A-01 | L | — | TODO |
| P6A-03 | Đồng bộ trạng thái (webhook/polling), xử lý `DeliveryFailed` → giao lại/hoàn về | P6A-02 | M | — | TODO |
| P6A-04 | Hiển thị vận chuyển cho khách ở trang theo dõi đơn | P6A-03 | S | — | TODO |

### 6B. Khuyến mãi (UC-20)
| ID | Task | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|
| P6B-01 | Schema + CRUD Promotion: thời gian, điều kiện, mức giảm, giới hạn, bật/tạm dừng | P5-05 | M | — | TODO |
| P6B-02 | Tích hợp vào checkout (backend vẫn tính lại — BR-04); xử lý mã sai/hết lượt | P6B-01, P4-04 | M | — | TODO |
| P6B-03 | Theo dõi mức sử dụng; test mã sai, vượt giới hạn | P6B-02 | S | — | TODO |

### 6C. Đánh giá sản phẩm (UC-21)
| ID | Task | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|
| P6C-01 | Schema + API đánh giá: chỉ người đã mua, mỗi sản phẩm một lần, trạng thái chờ duyệt/hiển thị | P5-02 | M | — | TODO |
| P6C-02 | Admin duyệt/ẩn đánh giá; hiển thị điểm trung bình ở trang sản phẩm | P6C-01 | S | — | TODO |

### 6D. Đổi trả / bảo hành (UC-22)
| ID | Task | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|
| P6D-01 | Schema + API yêu cầu đổi trả/bảo hành (lý do, bằng chứng) | P5-02 | M | — | TODO |
| P6D-02 | Quy trình Staff: kiểm tra → duyệt/từ chối → đổi/sửa/hoàn tiền → đóng; lưu lịch sử | P6D-01 | L | — | TODO |
| P6D-03 | Hoàn tiền qua Payment (xử lý lỗi hoàn tiền); đồng bộ trạng thái `Returned`/`Refunded` | P6D-02, P4-08 | L | — | TODO |

### 6E. Báo cáo kinh doanh (UC-32 — phần doanh thu/đơn)
| ID | Task | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|
| P6E-01 | Báo cáo doanh thu, số đơn, sản phẩm bán chạy theo khoảng thời gian; hiển thị thời điểm cập nhật | P5-02 | M | — | TODO |
| P6E-02 | Lọc/xuất báo cáo | P6E-01 | S | — | TODO |

### 6F. Nhật ký & sao lưu (UC-34)
| ID | Task | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|
| P6F-01 | Màn hình xem/lọc nhật ký quản trị (dựa trên audit log từ P1-06) | P1-06 | M | — | TODO |
| P6F-02 | Quy trình sao lưu/khôi phục theo quyền, có xác nhận và ghi audit; kiểm thử khôi phục thật | P6F-01 | L | — | TODO |

**Definition of Done phase:** mỗi nhóm đạt tiêu chí riêng + hồi quy luồng MVP (M6).

---

## 10. Phase 7 — AI

**Module:** AI & Knowledge
**Use Case:** UC-23, 24, 25, 26
**Business Rule:** BR-18, BR-20
**Test Case:** TC-10, TC-11
**Phụ thuộc chung:** Catalog + Inventory (Phase 2–3). Có thể làm song song với Phase 4–6 nếu đủ người.

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P7-01 | Chọn AI Provider, quota/chi phí; chốt chính sách lưu/xóa hội thoại và quyền riêng tư | NFR Riêng tư, QĐ #6 | P0-01 | S | — | TODO |
| P7-02 | AI Gateway/adapter: timeout, retry, **fallback khi provider lỗi** (mua hàng vẫn chạy) | BR-20, TC-11 | P7-01 | M | — | TODO |
| P7-03 | Tool calling **chỉ đọc**: tìm sản phẩm, kiểm tra tồn, lấy chi tiết (AI không sửa giá/tồn/đơn/thanh toán) | BR-18 | P7-02, P2-08 | M | — | TODO |
| P7-04 | Chatbot API + Conversation/ChatMessage + widget chat trên storefront | UC-23 | P7-03 | L | — | TODO |
| P7-05 | So sánh sản phẩm: lấy thông số hiện tại, chuẩn hóa tiêu chí, trình bày giống/khác | UC-24 | P7-03 | M | — | TODO |
| P7-06 | Knowledge base: upload tài liệu chính sách/bảo hành, chia đoạn, lập chỉ mục, quản lý phiên bản/kích hoạt | UC-26 | P7-01 | L | — | TODO |
| P7-07 | RAG: truy xuất tài liệu và trả lời có tham chiếu nguồn | UC-23, 26 | P7-06 | M | — | TODO |
| P7-08 | Semantic search: embedding sản phẩm, chỉ mục vector, lọc theo giá/tồn/trạng thái | UC-25 | P7-01, P2-08 | L | — | TODO |
| P7-09 | Guardrail: chống prompt injection, không lộ PII/dữ liệu nội bộ, giới hạn tần suất | NFR Bảo mật | P7-04 | M | — | TODO |
| P7-10 | Bộ câu hỏi kiểm thử chất lượng (giá/tồn/chính sách phải khớp dữ liệu hiện tại) + test AI lỗi | TC-10, 11 | P7-04…P7-08 | M | — | TODO |

**Definition of Done phase:** đạt M7.

---

## 11. Phase 8 — Data Mining / SPMF & Recommendation

**Module:** Pattern Mining (SPMF Adapter), Recommendation, Analytics
**Use Case:** UC-27, 28, 29, 30, 31, 33 (+ UC-32 phần hành vi)
**Business Rule:** BR-11 → BR-17, BR-20
**Test Case:** TC-13 → TC-20

> **Nguyên tắc:** SPMF chạy **nền** (theo lịch hoặc Admin yêu cầu), không bao giờ chạy trong request mở trang của khách. Recommendation chỉ đọc kết quả **đã được Admin duyệt**.

### 8.1 Chuẩn bị (có thể bắt đầu sớm, từ sau Phase 2)

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P8-01 | Kiểm tra giấy phép SPMF và nghĩa vụ phân phối trước khi chọn cách nhúng (jar/CLI/thư viện) — cần đối chiếu trên trang chính thức của SPMF | Mục 9.3 | — | S | — | TODO |
| P8-02 | POC: chạy SPMF thủ công trên file mẫu cho FP-Growth/Apriori và PrefixSpan; xác nhận định dạng input/output | UC-28–30 | P8-01 | M | — | TODO |
| P8-03 | Bộ sinh dữ liệu mô phỏng có cài sẵn một vài quy luật để kiểm chứng; **gắn nhãn `SIMULATED`** và hiển thị rõ trên giao diện Admin | Mục 1.2, QĐ #10 | P2-11 | M | — | TODO |

### 8.2 Pipeline dữ liệu và chạy SPMF

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P8-04 | Dataset builder: lấy đơn theo khoảng thời gian, **loại đơn hủy/thử nghiệm/không hợp lệ**, chuẩn hóa mã item (Product hay Variant theo QĐ #9) | BR-11, TC-13 | P4-02, P5-02 | L | — | TODO |
| P8-05 | Ẩn danh khách hàng; **không xuất email/SĐT/tên** sang file SPMF | BR-12, TC-14 | P8-04 | M | — | TODO |
| P8-06 | Exporter: định dạng transaction (mỗi đơn một transaction) và sequence (mỗi khách một chuỗi theo timestamp) | UC-28, 30 | P8-05 | M | — | TODO |
| P8-07 | `SPMFAdapter`: chạy tiến trình nền, giới hạn thời gian/dung lượng, parse output, xử lý lỗi | Mục 9.3 | P8-02, P8-06 | L | — | TODO |
| P8-08 | Schema: MiningRun, FrequentItemset, AssociationRule, SequentialPattern; lưu thời gian, dataset, thuật toán, tham số, trạng thái | BR-13 | P8-07 | M | — | TODO |
| P8-09 | Job runner: trạng thái `Queued/Running/Succeeded/Failed/Cancelled`, retry, chống chạy trùng | TC-16, 20 | P8-08 | L | — | TODO |

### 8.3 Các bài toán khai phá

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P8-10 | Frequent itemsets (Apriori hoặc FP-Growth) với ngưỡng support cấu hình được | UC-28 | P8-09 | M | — | TODO |
| P8-11 | Association rules A ⇒ B: support/confidence/lift, lọc luật chất lượng thấp, đánh dấu luật đủ điều kiện gợi ý | UC-29, BR-14, 15 | P8-10 | M | — | TODO |
| P8-12 | Sequential patterns (PrefixSpan): giữ đúng thứ tự thời gian **từng khách**, không trộn chuỗi nhiều khách | UC-30, BR-16, TC-18 | P8-09 | M | — | TODO |
| P8-13 | Xử lý dữ liệu rỗng/quá ít → trả "chưa đủ dữ liệu" thay vì tạo gợi ý vô căn cứ | TC-15 | P8-10 | S | — | TODO |

### 8.4 Quản trị, lập lịch và gợi ý

| ID | Task | Liên quan | Phụ thuộc | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|---|
| P8-14 | Admin: xem lần chạy, lọc theo thời gian/thuật toán, xem mẫu + chỉ số, **duyệt/bật/tắt luật**, xem nguồn dữ liệu | UC-31, BR-17, TC-19 | P8-11, P8-12 | L | — | TODO |
| P8-15 | Cấu hình và lập lịch khai phá (thuật toán, khoảng thời gian, ngưỡng, lịch) bằng Scheduler | UC-33 | P8-09 | M | — | TODO |
| P8-16 | Recommendation service: đọc luật đã duyệt, **lọc sản phẩm hết hàng/ngừng bán**, xếp hạng, trả kèm lý do | UC-27, TC-17 | P8-14, P2-08 | L | — | TODO |
| P8-17 | API `GET /recommendations` và `/products/{id}/frequently-bought-together`; fallback êm khi chưa có luật hoặc dịch vụ lỗi | UC-27, BR-20 | P8-16 | M | — | TODO |
| P8-18 | Frontend: khối gợi ý ở trang chủ/chi tiết/giỏ; ghi `RecommendationEvent` (impression/click) | UC-27 | P8-17 | M | — | TODO |
| P8-19 | Báo cáo hành vi: nhóm sản phẩm thường mua cùng, mẫu mua theo chuỗi; có chú thích "tương quan, không phải nhân quả" | UC-32, BR-15 | P8-14 | M | — | TODO |
| P8-20 | Test pipeline đầy đủ và chất lượng kết quả | TC-13…20 | P8-10…P8-19 | L | — | TODO |

**Definition of Done phase:** đạt M8.

---

## 12. Phase 9 — Nghiệm thu & bàn giao

| ID | Task | Liên quan | Cỡ | Owner | Trạng thái |
|---|---|---|---|---|---|
| P9-01 | Chạy toàn bộ 20 test case (TC-01 → TC-20) và ghi kết quả | Mục 11 | L | — | TODO |
| P9-02 | Test phân quyền, mua hàng, thanh toán, tồn kho (hồi quy cuối) | Mục 13 | M | — | TODO |
| P9-03 | Test AI fallback và độ đúng dữ liệu | TC-10, 11 | S | — | TODO |
| P9-04 | Test SPMF pipeline, job và chất lượng kết quả | TC-13…20 | S | — | TODO |
| P9-05 | Hướng dẫn cài đặt, vận hành, kịch bản demo (ghi rõ phần nào dùng dữ liệu mô phỏng) | Mục 13 | M | — | TODO |
| P9-06 | Rà soát checklist bàn giao mục 13 tài liệu phân tích | Mục 13 | S | — | TODO |

---

## 13. Truy vết: Use Case → Phase → Test Case

| Use Case | Phase | Test Case liên quan |
|---|---|---|
| UC-01 Đăng ký | 1 | TC-01 |
| UC-02 Đăng nhập/đăng xuất | 1 | TC-02, TC-03 |
| UC-03 Quên mật khẩu | 1 | — |
| UC-04, 05, 06 Duyệt/tìm/chi tiết | 3 | — |
| UC-07 Giỏ hàng | 3 | — |
| UC-08 Hồ sơ/địa chỉ | 3 | — |
| UC-09 Checkout | 4 | TC-05, 06, 07 |
| UC-10 Thanh toán | 4 | TC-08, 09 |
| UC-11 Theo dõi đơn | 4 | TC-04 |
| UC-12 Hủy đơn | 4 (MVP) / 6D | — |
| UC-13, 14 Catalog/biến thể | 2 | TC-12 |
| UC-15 Tồn kho | 2 | TC-05, 07 |
| UC-16 Xử lý đơn | 5 | TC-12 |
| UC-17 Vận chuyển | 6A | — |
| UC-18, 19 Người dùng/vai trò | 5 | TC-03, 12 |
| UC-20 Khuyến mãi | 6B | TC-06 |
| UC-21 Đánh giá | 6C | — |
| UC-22 Đổi trả/bảo hành | 6D | — |
| UC-23, 24, 25, 26 AI | 7 | TC-10, 11 |
| UC-27 Gợi ý | 8 | TC-17 |
| UC-28, 29, 30 Khai phá | 8 | TC-13, 15, 16, 18, 20 |
| UC-31 Duyệt kết quả | 8 | TC-19 |
| UC-32 Báo cáo | 6E + 8 | — |
| UC-33 Lập lịch khai phá | 8 | TC-20 |
| UC-34 Sao lưu/nhật ký | 6F | — |

> Một số Use Case chưa có Test Case đi kèm trong tài liệu phân tích (ví dụ UC-03, UC-21, UC-22). Nên bổ sung test case khi tách backlog ở `P0-07`.

---

## 14. Phân chia công việc theo vai trò

Đây là gợi ý theo **vai trò**, không phải số người — một người có thể đảm nhiệm nhiều vai trò.

| Vai trò | Trách nhiệm chính | Phase chủ lực |
|---|---|---|
| Backend – Core | Auth/RBAC, Catalog, Inventory, Order, Payment | 1, 2, 4, 5 |
| Backend – Integration | Provider thanh toán, vận chuyển, email, webhook | 4, 6A |
| Frontend – Storefront | Duyệt/tìm/chi tiết, giỏ, checkout, theo dõi đơn | 3, 4 |
| Frontend – Admin | Catalog, kho, đơn, người dùng, màn hình SPMF | 2, 5, 8 |
| AI Engineer | Gateway, tool calling, RAG, semantic search | 7 |
| Data/Mining Engineer | Dataset builder, SPMF Adapter, job, Recommendation | 8 |
| QA | Test case, test đồng thời/webhook, hồi quy, UAT | Toàn bộ, nặng ở 4, 5, 9 |
| DevOps/Tech Lead | Repo, CI, môi trường, review kiến trúc, bảo mật | 0, và xuyên suốt |

**Gợi ý nếu chỉ có 2–3 người:** (1) một người đi trục *Backend Core → Payment*, (2) một người đi trục *Frontend + Admin UI*, (3) người còn lại hỗ trợ Integration/QA ở Phase 4, sau MVP chuyển sang AI hoặc SPMF.

---

## 15. Kiểm soát tiến độ

### 15.1 Bảng theo dõi tổng hợp (cập nhật hàng tuần)

| Phase | Tổng task | DONE | DOING | BLOCKED | % hoàn thành | Mốc dự kiến | Mốc thực tế |
|---|---|---|---|---|---|---|---|
| 0 | 10 | | | | | | |
| 1 | 10 | | | | | | |
| 2 | 12 | | | | | | |
| 3 | 9 | | | | | | |
| 4 | 14 | | | | | | |
| 5 | 9 | | | | | | |
| 6 | 20 | | | | | | |
| 7 | 10 | | | | | | |
| 8 | 20 | | | | | | |
| 9 | 6 | | | | | | |

### 15.2 Nhịp làm việc gợi ý
- **Hàng ngày (10 phút):** mỗi người nói việc đang làm, việc bị chặn.
- **Hàng tuần:** cập nhật bảng 15.1, rà soát task `BLOCKED`/trễ, chia lại việc.
- **Cuối mỗi phase:** họp nghiệm thu theo exit criteria ở mục 1.3 trước khi mở phase tiếp theo.

### 15.3 Mẫu mô tả một task

```
ID:            P4-08
Tiêu đề:       Webhook thanh toán idempotent
Liên quan:     UC-10, BR-06, BR-07, TC-08, TC-09
Owner:         ...
Cỡ:            L
Phụ thuộc:     P4-07
Mô tả:         ...
Acceptance Criteria:
  - Webhook sai chữ ký bị từ chối, không đổi trạng thái thanh toán
  - Webhook gửi lặp không ghi nhận thanh toán hai lần
  - Số tiền/mã giao dịch không khớp thì không đánh dấu thành công
Test:          ...
```

### 15.4 Rủi ro chính cần theo dõi

| # | Rủi ro | Phase | Biện pháp |
|---|---|---|---|
| R1 | Bán vượt tồn khi nhiều người mua cùng lúc | 4 | Giữ hàng bằng khóa/transaction; test đồng thời (P4-14) |
| R2 | Ghi nhận thanh toán sai/trùng | 4 | Xác minh webhook + idempotent; không tin redirect |
| R3 | Lệch quyền (Staff/Customer truy cập vượt quyền) | 1–5 | Kiểm tra quyền ở backend; test phân quyền mỗi phase |
| R4 | Phụ thuộc provider ngoài (thanh toán, vận chuyển, AI) lỗi | 4, 6A, 7 | Timeout/retry/fallback; bắt đầu bằng mock |
| R5 | Chốt quyết định muộn gây làm lại | 0 | Bảng 3.1 có hạn chốt theo phase |
| R6 | Dữ liệu giao dịch thật quá ít cho SPMF | 8 | Báo "chưa đủ dữ liệu"; dùng dữ liệu mô phỏng có gắn nhãn |
| R7 | Rò rỉ PII vào dataset khai phá hoặc hội thoại AI | 7, 8 | Ẩn danh trong pipeline; guardrail AI; test TC-14 |
| R8 | Giấy phép SPMF hạn chế cách phân phối | 8 | Kiểm tra sớm (P8-01) |
| R9 | Task quá lớn, không theo dõi được | Mọi phase | Cấm nhận task XL; tách trước khi làm |
| R10 | Cố gắng làm AI/SPMF trước khi lõi thương mại ổn định | 7, 8 | Gate theo milestone; ưu tiên MVP |

---

## 16. Danh sách kiểm tra nhanh trước khi bắt đầu code

- [ ] Đã chốt tối thiểu quyết định #1–5 và #7 (bảng 3.1)
- [ ] Đã chốt tech stack và dựng repo + CI
- [ ] Đã có API spec và wireframe cho các luồng MVP
- [ ] Đã tách Use Case thành task, gán Owner và cỡ ≤ L
- [ ] Đã thống nhất Definition of Ready / Done
- [ ] Đã quy định cách review code và ai review Phase 4
