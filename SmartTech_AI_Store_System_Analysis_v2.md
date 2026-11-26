# SMARTTECH AI STORE
## Báo cáo phân tích và thiết kế hệ thống (System Analysis & Design)

**Phiên bản:** 2.0  
**Kiến trúc định hướng:** Modular Monolith  
**Mục đích:** Tài liệu thống nhất yêu cầu, nghiệp vụ, Use Case, kiến trúc và định hướng tích hợp AI/SPMF để team phát triển.

---

## 1. Tổng quan

SmartTech AI Store là website thương mại điện tử chuyên bán điện thoại và phụ kiện công nghệ. Hệ thống gồm khu vực mua sắm cho khách hàng và khu vực quản trị cho nhân viên/Admin.

### 1.1 Mục tiêu
- Cho phép khách hàng duyệt, tìm kiếm, chọn mua và theo dõi sản phẩm.
- Quản lý tập trung sản phẩm, biến thể, tồn kho, đơn hàng, thanh toán.
- Hỗ trợ nhân viên vận hành cửa hàng và Admin quản trị.
- Tích hợp AI chatbot, so sánh sản phẩm, RAG và tìm kiếm ngữ nghĩa.
- Tích hợp SPMF để khai phá quy luật mua hàng, hỗ trợ gợi ý sản phẩm và phân tích hành vi.

### 1.2 Phạm vi theo giai đoạn

| Giai đoạn | Phạm vi |
|---|---|
| MVP | Tài khoản, phân quyền, catalog, tìm kiếm/lọc, giỏ hàng, checkout, đơn hàng, thanh toán cơ bản, tồn kho, Admin |
| P2 | Vận chuyển, khuyến mãi, đánh giá, đổi trả/bảo hành, báo cáo |
| AI | Chatbot, so sánh sản phẩm, RAG, semantic search |
| Data Mining | SPMF: frequent itemsets, association rules, sequential patterns, recommendation |

**Nguyên tắc:** Hoàn thành luồng thương mại điện tử cốt lõi trước. SPMF cần dữ liệu giao dịch đủ tốt; giai đoạn đầu có thể dùng dữ liệu mô phỏng để học và kiểm chứng kỹ thuật, nhưng không được trình bày kết quả mô phỏng như kết quả từ khách hàng thật.

---

## 2. Actors

| Actor | Mô tả | Quyền/chức năng |
|---|---|---|
| Guest | Người chưa đăng nhập | Duyệt, tìm kiếm, xem sản phẩm; đăng ký/đăng nhập; AI công khai nếu bật |
| Customer | Khách hàng đăng nhập | Hồ sơ, địa chỉ, giỏ hàng, checkout, thanh toán, theo dõi đơn, đánh giá, hậu mãi, gợi ý |
| Staff | Nhân viên | Quản lý sản phẩm/kho/đơn/hậu mãi theo quyền |
| Admin | Quản trị viên | Quản lý người dùng, nhân viên, vai trò, nghiệp vụ, cấu hình AI/SPMF, báo cáo |
| Payment Provider | Đơn vị thanh toán | Xử lý giao dịch và gửi webhook/callback |
| Shipping Provider | Đơn vị vận chuyển | Nhận yêu cầu giao và cập nhật vận đơn |
| AI Provider | Dịch vụ AI ngoài | Xử lý ngôn ngữ và tạo phản hồi |
| Scheduler | Bộ lập lịch | Kích hoạt tác vụ khai phá dữ liệu định kỳ |

AI Assistant, Recommendation Engine và SPMF Engine là thành phần nội bộ, không có quyền truy cập dữ liệu độc lập. Mọi thao tác phải được backend kiểm soát.

---

## 3. Danh sách Use Case

### 3.1 Quy ước ưu tiên
- **MVP:** bắt buộc cho phiên bản bán hàng đầu tiên.
- **P2:** triển khai sau MVP.
- **AI:** chức năng AI.
- **DM:** khai phá dữ liệu/SPMF.

| Mã | Use Case | Actor chính | Ưu tiên |
|---|---|---|---|
| UC-01 | Đăng ký tài khoản | Guest | MVP |
| UC-02 | Đăng nhập/đăng xuất | Guest, Customer, Staff, Admin | MVP |
| UC-03 | Quên/đặt lại mật khẩu | Guest | MVP |
| UC-04 | Duyệt danh mục | Guest, Customer | MVP |
| UC-05 | Tìm kiếm và lọc sản phẩm | Guest, Customer | MVP |
| UC-06 | Xem chi tiết sản phẩm/biến thể | Guest, Customer | MVP |
| UC-07 | Quản lý giỏ hàng | Customer | MVP |
| UC-08 | Quản lý hồ sơ và địa chỉ | Customer | MVP |
| UC-09 | Checkout và tạo đơn | Customer | MVP |
| UC-10 | Thanh toán đơn hàng | Customer, Payment Provider | MVP |
| UC-11 | Xem lịch sử/theo dõi đơn | Customer | MVP |
| UC-12 | Hủy đơn theo điều kiện | Customer, Staff | MVP/P2 |
| UC-13 | Quản lý sản phẩm/danh mục/thương hiệu | Staff, Admin | MVP |
| UC-14 | Quản lý biến thể và hình ảnh | Staff, Admin | MVP |
| UC-15 | Quản lý tồn kho | Staff, Admin | MVP |
| UC-16 | Xử lý và cập nhật trạng thái đơn | Staff, Admin | MVP |
| UC-17 | Quản lý vận chuyển | Staff, Shipping Provider | P2 |
| UC-18 | Quản lý người dùng/khóa tài khoản | Admin | MVP |
| UC-19 | Quản lý nhân viên, vai trò, quyền | Admin | MVP |
| UC-20 | Quản lý khuyến mãi | Admin | P2 |
| UC-21 | Đánh giá sản phẩm | Customer | P2 |
| UC-22 | Đổi trả/bảo hành | Customer, Staff, Admin | P2 |
| UC-23 | Tư vấn bằng AI chatbot | Guest, Customer | AI |
| UC-24 | So sánh sản phẩm | Guest, Customer | AI |
| UC-25 | Tìm kiếm ngữ nghĩa | Guest, Customer | AI |
| UC-26 | Quản lý tài liệu tri thức AI | Admin | AI |
| UC-27 | Nhận gợi ý sản phẩm | Customer | AI/DM |
| UC-28 | Khai phá tập sản phẩm phổ biến | Admin, Scheduler | DM |
| UC-29 | Khai phá luật kết hợp | Admin, Scheduler | DM |
| UC-30 | Khai phá mẫu mua hàng tuần tự | Admin, Scheduler | DM |
| UC-31 | Xem/duyệt kết quả khai phá | Admin | DM |
| UC-32 | Báo cáo kinh doanh và hành vi | Admin | P2/DM |
| UC-33 | Cấu hình/lập lịch tác vụ khai phá | Admin | DM |
| UC-34 | Sao lưu/khôi phục và nhật ký quản trị | Admin | P2 |

### 3.2 Use Case Diagram

```mermaid
flowchart TB
  Guest[Guest]
  Customer[Customer]
  Staff[Staff]
  Admin[Admin]
  Pay[Payment Provider]
  Ship[Shipping Provider]
  AIProvider[AI Provider]
  Scheduler[Scheduler]
  subgraph SYS[SmartTech AI Store]
    U1([Register/Login/Reset Password])
    U2([Browse/Search/View Products])
    U3([Manage Profile and Address])
    U4([Manage Cart])
    U5([Checkout and Create Order])
    U6([Payment])
    U7([Track/Cancel Order])
    U8([Review Product])
    U9([Manage Catalog])
    U10([Manage Inventory])
    U11([Process Orders and Shipping])
    U12([Manage Users/Roles/Staff])
    U13([Manage Promotions])
    U14([Returns and Warranty])
    U15([AI Chat/Compare/Semantic Search])
    U16([Manage AI Knowledge])
    U17([Receive Recommendations])
    U18([Frequent Itemset Mining])
    U19([Association Rule Mining])
    U20([Sequential Pattern Mining])
    U21([Review Mining Results/Configure Jobs])
    U22([Business and Customer Analytics])
  end
  Guest --> U1
  Guest --> U2
  Guest --> U15
  Customer --> U1
  Customer --> U2
  Customer --> U3
  Customer --> U4
  Customer --> U5
  Customer --> U6
  Customer --> U7
  Customer --> U8
  Customer --> U14
  Customer --> U15
  Customer --> U17
  Staff --> U9
  Staff --> U10
  Staff --> U11
  Staff --> U14
  Admin --> U9
  Admin --> U10
  Admin --> U11
  Admin --> U12
  Admin --> U13
  Admin --> U14
  Admin --> U16
  Admin --> U18
  Admin --> U19
  Admin --> U20
  Admin --> U21
  Admin --> U22
  Pay --> U6
  Ship --> U11
  AIProvider --> U15
  Scheduler --> U18
  Scheduler --> U19
  Scheduler --> U20
```

---

## 4. Đặc tả Use Case

Các đặc tả dưới đây đủ để phân chia backlog ở mức chức năng. Request/response, validation chi tiết và giao diện sẽ được đặc tả riêng trong API Specification và UI Specification.

### Nhóm A - Tài khoản và mua sắm

#### UC-01 - Đăng ký tài khoản
- **Actor:** Guest.
- **Tiền điều kiện:** Chưa đăng nhập.
- **Luồng chính:** Mở đăng ký → nhập thông tin → hệ thống kiểm tra dữ liệu và email duy nhất → tạo tài khoản → xác minh email nếu chính sách yêu cầu.
- **Ngoại lệ:** Email đã tồn tại, dữ liệu không hợp lệ, mật khẩu không đạt yêu cầu.
- **Hậu điều kiện:** Tài khoản được tạo ở trạng thái phù hợp.

#### UC-02 - Đăng nhập/đăng xuất
- **Actor:** Guest, Customer, Staff, Admin.
- **Tiền điều kiện:** Tài khoản tồn tại, không bị khóa.
- **Luồng chính:** Nhập thông tin → xác thực → xác định vai trò → cấp phiên truy cập. Khi đăng xuất, phiên được kết thúc/vô hiệu hóa.
- **Ngoại lệ:** Sai thông tin, tài khoản khóa, tài khoản chưa xác minh.
- **Hậu điều kiện:** Phiên đăng nhập được tạo hoặc kết thúc an toàn.

#### UC-03 - Quên/đặt lại mật khẩu
- **Actor:** Guest.
- **Luồng chính:** Nhập email → nhận mã/liên kết → xác minh → nhập mật khẩu mới → cập nhật thông tin xác thực.
- **Ngoại lệ:** Mã sai, hết hạn hoặc đã sử dụng.
- **Hậu điều kiện:** Mật khẩu mới có hiệu lực; mã đặt lại không tái sử dụng được.

#### UC-04 - Duyệt danh mục
- **Actor:** Guest, Customer.
- **Luồng chính:** Mở cửa hàng → chọn danh mục → hệ thống hiển thị sản phẩm đang công khai → chọn sản phẩm.
- **Ngoại lệ:** Danh mục không tồn tại hoặc không có sản phẩm.
- **Hậu điều kiện:** Danh sách phù hợp được hiển thị.

#### UC-05 - Tìm kiếm và lọc sản phẩm
- **Actor:** Guest, Customer.
- **Luồng chính:** Nhập từ khóa/chọn bộ lọc danh mục, thương hiệu, giá, tình trạng, thuộc tính → hệ thống tìm kiếm, sắp xếp, phân trang → hiển thị kết quả.
- **Ngoại lệ:** Không có kết quả hoặc bộ lọc không hợp lệ.
- **Hậu điều kiện:** Kết quả phù hợp được hiển thị.

#### UC-06 - Xem chi tiết sản phẩm/biến thể
- **Actor:** Guest, Customer.
- **Luồng chính:** Chọn sản phẩm → hiển thị mô tả, ảnh, thông số, biến thể, giá và tồn → chọn biến thể.
- **Ngoại lệ:** Sản phẩm không tồn tại/ngừng kinh doanh.
- **Hậu điều kiện:** Người dùng có thông tin để quyết định mua.

#### UC-07 - Quản lý giỏ hàng
- **Actor:** Customer.
- **Tiền điều kiện:** Đăng nhập, trừ khi team quyết định hỗ trợ giỏ hàng Guest.
- **Luồng chính:** Chọn biến thể/số lượng → thêm vào giỏ → kiểm tra trạng thái sản phẩm → sửa số lượng/xóa → xem tạm tính.
- **Ngoại lệ:** Biến thể không hợp lệ, sản phẩm ngừng bán, số lượng không hợp lệ.
- **Hậu điều kiện:** Giỏ được cập nhật; giá trong giỏ chỉ là tạm tính.

#### UC-08 - Quản lý hồ sơ và địa chỉ
- **Actor:** Customer.
- **Luồng chính:** Mở hồ sơ → xem/cập nhật thông tin → thêm/sửa/xóa địa chỉ → chọn địa chỉ mặc định → lưu.
- **Ngoại lệ:** Dữ liệu sai hoặc địa chỉ đang được dùng trong giao dịch cần bảo toàn snapshot.
- **Hậu điều kiện:** Hồ sơ và địa chỉ được cập nhật.

### Nhóm B - Checkout, thanh toán, đơn hàng

#### UC-09 - Checkout và tạo đơn
- **Actor:** Customer.
- **Tiền điều kiện:** Giỏ có sản phẩm và người dùng đáp ứng chính sách checkout.
- **Luồng chính:** Chọn checkout → chọn địa chỉ/phương thức giao → chọn thanh toán → backend kiểm tra lại giá, khuyến mãi, tồn kho → tính tổng tiền → khách xác nhận → tạo Order và OrderItem snapshot.
- **Ngoại lệ:** Giỏ rỗng, hết hàng, giá thay đổi, mã giảm giá sai, lỗi tạo đơn.
- **Hậu điều kiện:** Đơn được tạo với trạng thái ban đầu hợp lệ.

#### UC-10 - Thanh toán
- **Actor:** Customer, Payment Provider.
- **Tiền điều kiện:** Đơn tồn tại và được phép thanh toán.
- **Luồng chính:** Tạo yêu cầu thanh toán → khách thanh toán → provider gửi webhook → backend xác minh chữ ký, mã giao dịch, số tiền → cập nhật Payment và thông báo kết quả cho Order.
- **Ngoại lệ:** Giao dịch thất bại/hết hạn, webhook sai chữ ký hoặc lặp, provider lỗi.
- **Hậu điều kiện:** Kết quả được ghi nhận chính xác, không ghi trùng.
- **Lưu ý:** Redirect trình duyệt không phải bằng chứng thanh toán thành công.

#### UC-11 - Xem lịch sử/theo dõi đơn
- **Actor:** Customer.
- **Tiền điều kiện:** Đăng nhập.
- **Luồng chính:** Mở lịch sử → chọn đơn → kiểm tra quyền sở hữu → hiển thị chi tiết, thanh toán, trạng thái, vận chuyển.
- **Ngoại lệ:** Đơn không tồn tại/không thuộc khách hàng.
- **Hậu điều kiện:** Chỉ xem được đơn của chính mình.

#### UC-12 - Hủy đơn
- **Actor:** Customer, Staff.
- **Luồng chính:** Gửi yêu cầu hủy → kiểm tra trạng thái/chính sách → chấp nhận hoặc từ chối → nếu đã thanh toán thì khởi tạo hoàn tiền theo quy định → lưu lịch sử.
- **Ngoại lệ:** Đơn đã bàn giao vận chuyển/không đủ điều kiện; hoàn tiền lỗi.
- **Hậu điều kiện:** Trạng thái đơn và thanh toán nhất quán.

#### UC-17 - Quản lý vận chuyển
- **Actor:** Staff, Shipping Provider.
- **Luồng chính:** Tạo yêu cầu giao → gửi thông tin cho provider → nhận mã vận đơn → đồng bộ trạng thái → hiển thị cho khách.
- **Ngoại lệ:** API lỗi, địa chỉ không hợp lệ, giao thất bại.
- **Hậu điều kiện:** Vận đơn và lịch sử được cập nhật.

### Nhóm C - Vận hành cửa hàng

#### UC-13 - Quản lý sản phẩm/danh mục/thương hiệu
- **Actor:** Staff, Admin theo quyền.
- **Luồng chính:** Xem danh sách → tạo/xem/sửa/ẩn → kiểm tra dữ liệu và quyền → lưu → ghi nhật ký.
- **Ngoại lệ:** Tên/slug trùng, dữ liệu thiếu, không đủ quyền.
- **Hậu điều kiện:** Catalog được cập nhật.

#### UC-14 - Quản lý biến thể và hình ảnh
- **Actor:** Staff, Admin.
- **Luồng chính:** Chọn sản phẩm → thêm/sửa/ngừng bán biến thể → nhập SKU và thuộc tính → quản lý ảnh → lưu.
- **Ngoại lệ:** SKU trùng; biến thể đã được tham chiếu bởi giao dịch cũ.
- **Hậu điều kiện:** Biến thể và ảnh được cập nhật, không phá lịch sử đơn.

#### UC-15 - Quản lý tồn kho
- **Actor:** Staff, Admin.
- **Luồng chính:** Chọn kho/biến thể → xem tồn → nhập/xuất/điều chỉnh → nhập số lượng và lý do → xác nhận → cập nhật tồn và StockMovement.
- **Ngoại lệ:** Số lượng sai, tồn âm, không đủ quyền.
- **Hậu điều kiện:** Tồn và lịch sử biến động nhất quán.

#### UC-16 - Xử lý đơn hàng
- **Actor:** Staff, Admin.
- **Luồng chính:** Mở hàng đợi → xem đơn → xác minh thanh toán/tồn → xác nhận → chuẩn bị hàng → bàn giao vận chuyển → cập nhật trạng thái.
- **Ngoại lệ:** Đơn hủy, thanh toán chưa hợp lệ, thiếu hàng, provider lỗi.
- **Hậu điều kiện:** Trạng thái và lịch sử xử lý được cập nhật.

#### UC-18 - Quản lý người dùng
- **Actor:** Admin.
- **Luồng chính:** Tìm người dùng → xem hồ sơ → khóa/mở khóa → nhập lý do → lưu nhật ký.
- **Ngoại lệ:** Người dùng không tồn tại; thao tác làm mất Admin cuối cùng.
- **Hậu điều kiện:** Trạng thái tài khoản được cập nhật an toàn.

#### UC-19 - Quản lý nhân viên, vai trò và quyền
- **Actor:** Admin.
- **Luồng chính:** Tạo/cập nhật nhân viên → gán vai trò/quyền → lưu → backend áp dụng kiểm tra quyền.
- **Ngoại lệ:** Vai trò không hợp lệ; tự tước quyền Admin cuối cùng.
- **Hậu điều kiện:** Quyền được cập nhật và có audit log.

#### UC-20 - Quản lý khuyến mãi
- **Actor:** Admin.
- **Luồng chính:** Tạo chương trình → cấu hình thời gian, điều kiện, mức giảm, giới hạn → kích hoạt/tạm dừng → theo dõi sử dụng.
- **Ngoại lệ:** Thời gian/điều kiện không hợp lệ; vượt giới hạn.
- **Hậu điều kiện:** Khuyến mãi áp dụng đúng điều kiện.

#### UC-21 - Đánh giá sản phẩm
- **Actor:** Customer.
- **Tiền điều kiện:** Đã mua sản phẩm theo chính sách đánh giá.
- **Luồng chính:** Chọn sản phẩm trong đơn → nhập điểm/nhận xét → gửi → kiểm tra điều kiện → hiển thị hoặc chờ duyệt.
- **Ngoại lệ:** Chưa mua, đã đánh giá, nội dung vi phạm.
- **Hậu điều kiện:** Đánh giá được lưu với trạng thái phù hợp.

#### UC-22 - Đổi trả/bảo hành
- **Actor:** Customer, Staff, Admin.
- **Luồng chính:** Khách chọn đơn/sản phẩm → gửi lý do/bằng chứng → nhân viên kiểm tra → duyệt/từ chối → tiếp nhận/kiểm tra → đổi hàng, sửa chữa hoặc hoàn tiền → đóng yêu cầu.
- **Ngoại lệ:** Hết hạn, không đủ điều kiện, thiếu bằng chứng, hoàn tiền lỗi.
- **Hậu điều kiện:** Yêu cầu có trạng thái và lịch sử xử lý.

### Nhóm D - AI

#### UC-23 - Tư vấn bằng AI chatbot
- **Actor:** Guest, Customer; AI Provider hỗ trợ.
- **Luồng chính:** Gửi câu hỏi → AI phân tích ý định → gọi công cụ tìm catalog/kiểm tra tồn/tra cứu tri thức → tổng hợp dữ liệu → trả lời kèm tham chiếu.
- **Ngoại lệ:** Provider lỗi, câu hỏi mơ hồ, không tìm thấy dữ liệu.
- **Hậu điều kiện:** Hội thoại được lưu theo chính sách; AI không tự sửa giá/tồn/đơn.

#### UC-24 - So sánh sản phẩm
- **Actor:** Guest, Customer.
- **Luồng chính:** Chọn ít nhất hai sản phẩm → lấy thông số hiện tại → chuẩn hóa tiêu chí → trình bày điểm giống/khác.
- **Ngoại lệ:** Sản phẩm không tồn tại hoặc thiếu dữ liệu.
- **Hậu điều kiện:** So sánh dựa trên catalog.

#### UC-25 - Tìm kiếm ngữ nghĩa
- **Actor:** Guest, Customer.
- **Luồng chính:** Nhập nhu cầu tự nhiên → xử lý ý định → truy xuất sản phẩm liên quan → lọc theo giá/tồn/trạng thái → hiển thị.
- **Ngoại lệ:** Không có kết quả hoặc dịch vụ tìm kiếm lỗi.
- **Hậu điều kiện:** Kết quả phù hợp ý định.

#### UC-26 - Quản lý tài liệu tri thức AI
- **Actor:** Admin.
- **Luồng chính:** Tải chính sách/bảo hành/hướng dẫn → kiểm tra định dạng/quyền → xử lý và lập chỉ mục → kích hoạt phiên bản.
- **Ngoại lệ:** Tệp lỗi, trùng, xử lý thất bại.
- **Hậu điều kiện:** Tài liệu có thể truy xuất và truy vết phiên bản.

### Nhóm E - Recommendation và SPMF

#### UC-27 - Nhận gợi ý sản phẩm
- **Actor:** Customer.
- **Luồng chính:** Mở trang chủ/chi tiết/giỏ → Recommendation Service lấy luật/mẫu/ngữ cảnh → loại sản phẩm ngừng bán/hết hàng → xếp hạng → hiển thị lý do.
- **Ngoại lệ:** Chưa đủ dữ liệu hoặc dịch vụ gợi ý lỗi.
- **Hậu điều kiện:** Gợi ý hiển thị; có thể ghi nhận impression/click để đánh giá.

#### UC-28 - Khai phá tập sản phẩm phổ biến
- **Actor:** Admin, Scheduler.
- **Luồng chính:** Chọn khoảng thời gian/tập đơn → lọc đơn hợp lệ → mỗi đơn thành transaction gồm mã sản phẩm → chọn Apriori/FP-Growth và ngưỡng support → chạy SPMF → lưu mẫu và tham số.
- **Ngoại lệ:** Dữ liệu rỗng/sai định dạng, tham số sai, job lỗi.
- **Hậu điều kiện:** Frequent itemsets được lưu kèm phiên chạy và dữ liệu nguồn.

#### UC-29 - Khai phá luật kết hợp
- **Actor:** Admin, Scheduler.
- **Luồng chính:** Chọn frequent itemsets → cấu hình confidence/lift → sinh luật A ⇒ B → lọc luật → lưu chỉ số và đánh dấu luật đủ điều kiện recommendation.
- **Ngoại lệ:** Không có itemset, ngưỡng không hợp lệ, support quá thấp.
- **Hậu điều kiện:** Luật được lưu kèm support, confidence, lift và thời điểm khai phá.

#### UC-30 - Khai phá mẫu mua hàng tuần tự
- **Actor:** Admin, Scheduler.
- **Luồng chính:** Lấy lịch sử mua theo khách đã ẩn danh → sắp xếp giao dịch theo thời gian → mỗi khách là một sequence → chạy PrefixSpan/thuật toán phù hợp → lọc theo support/độ dài → lưu kết quả.
- **Ngoại lệ:** Thiếu timestamp, dữ liệu ít hoặc chuỗi không hợp lệ.
- **Hậu điều kiện:** Sequential patterns được lưu cùng tham số.
- **Lưu ý:** Không trộn giao dịch của nhiều khách thành một chuỗi; phải giữ đúng thứ tự thời gian từng khách.

#### UC-31 - Xem/duyệt kết quả khai phá
- **Actor:** Admin.
- **Luồng chính:** Mở màn hình SPMF → lọc theo thời gian/thuật toán → xem mẫu và chỉ số → bật/tắt luật → xem nguồn dữ liệu.
- **Ngoại lệ:** Chưa có lần chạy hoặc kết quả hết hiệu lực.
- **Hậu điều kiện:** Chỉ kết quả được duyệt mới được sử dụng.

#### UC-32 - Báo cáo kinh doanh và hành vi
- **Actor:** Admin.
- **Luồng chính:** Chọn khoảng thời gian → xem doanh thu, đơn, sản phẩm bán chạy, nhóm sản phẩm thường mua cùng, mẫu mua theo chuỗi → lọc/xuất.
- **Ngoại lệ:** Không có dữ liệu hoặc dữ liệu chưa cập nhật.
- **Hậu điều kiện:** Báo cáo hiển thị thời điểm cập nhật.

#### UC-33 - Cấu hình/lập lịch khai phá
- **Actor:** Admin, Scheduler.
- **Luồng chính:** Chọn thuật toán, khoảng thời gian, ngưỡng, lịch chạy → lưu cấu hình → Scheduler thực thi → ghi trạng thái.
- **Ngoại lệ:** Tham số sai, job đang chạy, thiếu tài nguyên.
- **Hậu điều kiện:** Cấu hình và lịch được lưu, có thể theo dõi.

#### UC-34 - Sao lưu/khôi phục và nhật ký quản trị
- **Actor:** Admin.
- **Luồng chính:** Xem nhật ký → lọc thao tác → yêu cầu sao lưu/khôi phục theo quyền → xác nhận → ghi audit.
- **Ngoại lệ:** Không đủ quyền, bản sao lỗi, khôi phục không tương thích.
- **Hậu điều kiện:** Thao tác quản trị được ghi nhận.

---

## 5. Quy trình nghiệp vụ và sơ đồ

### 5.1 Activity Diagram - Checkout

```mermaid
flowchart TD
  A([Start]) --> B[Mở giỏ hàng]
  B --> C{Giỏ có sản phẩm?}
  C -- Không --> D[Thông báo giỏ trống] --> Z([End])
  C -- Có --> E[Chọn địa chỉ và phương thức giao]
  E --> F[Chọn thanh toán]
  F --> G[Kiểm tra lại giá và khuyến mãi]
  G --> H[Kiểm tra tồn kho]
  H --> I{Đủ hàng?}
  I -- Không --> J[Thông báo và cập nhật giỏ] --> B
  I -- Có --> K[Tính tổng tiền]
  K --> L[Khách xác nhận]
  L --> M[Tạo đơn và snapshot chi tiết]
  M --> N{Thanh toán online?}
  N -- Có --> O[Khởi tạo giao dịch]
  O --> P[Provider xử lý]
  P --> Q{Webhook hợp lệ và thành công?}
  Q -- Có --> R[Cập nhật Payment]
  Q -- Không --> S[Giữ trạng thái chờ/thất bại]
  N -- COD --> T[Chờ thu tiền]
  R --> U[Cập nhật đơn theo chính sách]
  S --> V[Thông báo kết quả]
  T --> U
  U --> W[Gửi xác nhận đơn]
  V --> Z
  W --> Z
```

### 5.2 Sequence Diagram - Thanh toán

```mermaid
sequenceDiagram
  actor Customer
  participant Web as Website
  participant Order as Order Module
  participant Stock as Inventory
  participant Pay as Payment
  participant Gateway as Payment Provider
  Customer->>Web: Xác nhận checkout
  Web->>Order: Gửi yêu cầu tạo đơn
  Order->>Stock: Kiểm tra/giữ hàng
  Stock-->>Order: Kết quả tồn kho
  alt Không đủ hàng
    Order-->>Web: Từ chối
    Web-->>Customer: Thông báo
  else Đủ hàng
    Order->>Order: Tạo đơn Pending
    Order->>Pay: Tạo yêu cầu thanh toán
    Pay->>Gateway: Khởi tạo giao dịch
    Gateway-->>Pay: URL thanh toán
    Pay-->>Web: Thông tin thanh toán
    Web-->>Customer: Chuyển tới provider
    Customer->>Gateway: Thanh toán
    Gateway->>Pay: Webhook
    Pay->>Pay: Xác minh chữ ký, mã giao dịch, số tiền
    Pay->>Order: Gửi kết quả đã xác minh
    Order->>Stock: Xác nhận trừ/giữ tồn theo chính sách
    Order-->>Web: Trạng thái đơn
  end
```

### 5.3 Sequence Diagram - AI chatbot

```mermaid
sequenceDiagram
  actor Customer
  participant Web as Website
  participant AI as AI Module
  participant LLM as AI Provider
  participant Catalog
  participant Stock as Inventory
  participant KB as Knowledge Base
  Customer->>Web: Gửi câu hỏi
  Web->>AI: Câu hỏi + conversationId
  AI->>LLM: Phân tích ý định
  alt Cần thông tin sản phẩm
    LLM-->>AI: Yêu cầu tìm sản phẩm
    AI->>Catalog: Tìm catalog
    Catalog-->>AI: Thông tin sản phẩm
    AI->>Stock: Kiểm tra tồn
    Stock-->>AI: Tình trạng tồn
  else Cần chính sách
    LLM-->>AI: Yêu cầu truy xuất tri thức
    AI->>KB: Tìm tài liệu
    KB-->>AI: Nội dung liên quan
  end
  AI->>LLM: Cung cấp dữ liệu đã truy xuất
  LLM-->>AI: Câu trả lời
  AI-->>Web: Trả lời + tham chiếu
  Web-->>Customer: Hiển thị
```

### 5.4 Activity Diagram - SPMF Pipeline

```mermaid
flowchart TD
  A([Theo lịch hoặc Admin yêu cầu]) --> B[Chọn khoảng thời gian và tập đơn]
  B --> C[Lọc đơn hợp lệ, ẩn danh khách]
  C --> D[Chuẩn hóa mã sản phẩm]
  D --> E{Kiểu khai phá?}
  E -- Itemset --> F[Mỗi đơn thành transaction]
  E -- Sequential --> G[Mỗi khách thành chuỗi theo thời gian]
  F --> H[Apriori hoặc FP-Growth]
  G --> I[PrefixSpan hoặc thuật toán tuần tự]
  H --> J[Đọc itemsets và sinh luật]
  I --> K[Đọc sequential patterns]
  J --> L[Kiểm tra chất lượng và lưu phiên chạy]
  K --> L
  L --> M[Admin duyệt kết quả]
  M --> N[Recommendation sử dụng kết quả hợp lệ]
  N --> Z([End])
```

### 5.5 Component Diagram - Modular Monolith

```mermaid
flowchart TB
  Client[Customer Website / Admin]
  subgraph APP[SmartTech AI Store]
    Auth[Authentication]
    User[User]
    Catalog[Catalog]
    Inventory[Inventory]
    Cart[Cart]
    Order[Order]
    Payment[Payment]
    Promotion[Promotion]
    Shipping[Shipping]
    Review[Review]
    AI[AI and Knowledge]
    Recommend[Recommendation]
    Mining[Pattern Mining / SPMF Adapter]
    Analytics[Analytics]
  end
  DB[(Business Data)]
  MiningDB[(Mining Results)]
  PayProvider[Payment Provider]
  ShipProvider[Shipping Provider]
  AIProvider[AI Provider]
  SPMF[SPMF Library or CLI]
  Client --> Auth
  Client --> Catalog
  Client --> Cart
  Client --> Order
  Client --> AI
  Client --> Recommend
  Auth --> User
  Cart --> Catalog
  Order --> Inventory
  Order --> Promotion
  Order --> Payment
  Order --> Shipping
  Review --> Order
  AI --> Catalog
  AI --> Inventory
  AI --> AIProvider
  Mining --> DB
  Mining --> SPMF
  Mining --> MiningDB
  Recommend --> MiningDB
  Recommend --> Catalog
  Recommend --> Inventory
  Analytics --> Order
  Analytics --> Mining
  Payment --> PayProvider
  Shipping --> ShipProvider
```

**Nguyên tắc:** SPMF chạy nền qua Pattern Mining Adapter; không chạy trong request mở trang của khách. Recommendation chỉ đọc kết quả đã được kiểm tra/duyệt.

### 5.6 State Diagram - Đơn hàng

```mermaid
stateDiagram-v2
  [*] --> Pending
  Pending --> Confirmed: Xác nhận
  Pending --> Cancelled: Hủy/hết hạn
  Confirmed --> Processing: Chuẩn bị hàng
  Confirmed --> Cancelled: Hủy được duyệt
  Processing --> Shipped: Bàn giao vận chuyển
  Processing --> Cancelled: Hủy được duyệt
  Shipped --> Delivered: Giao thành công
  Shipped --> DeliveryFailed: Giao thất bại
  DeliveryFailed --> Shipped: Giao lại
  DeliveryFailed --> Returned: Hoàn về cửa hàng
  Delivered --> Completed: Hoàn tất
  Delivered --> ReturnRequested: Yêu cầu đổi trả
  ReturnRequested --> Returned: Chấp nhận
  ReturnRequested --> Completed: Từ chối
  Returned --> Refunded: Hoàn tiền
  Cancelled --> [*]
  Completed --> [*]
  Refunded --> [*]
```

Trạng thái đơn hàng và thanh toán phải được quản lý riêng.

---

## 6. Domain Model

```mermaid
classDiagram
  class User
  class Role
  class Address
  class Product
  class Brand
  class Category
  class ProductVariant
  class ProductImage
  class Warehouse
  class Inventory
  class StockMovement
  class Cart
  class CartItem
  class Order
  class OrderItem
  class Payment
  class Shipment
  class Promotion
  class Review
  class Conversation
  class ChatMessage
  class KnowledgeDocument
  class MiningRun
  class FrequentItemset
  class AssociationRule
  class SequentialPattern
  class RecommendationEvent
  User "*" -- "*" Role
  User "1" -- "*" Address
  Brand "1" -- "*" Product
  Category "1" -- "*" Product
  Product "1" -- "*" ProductVariant
  Product "1" -- "*" ProductImage
  Warehouse "1" -- "*" Inventory
  ProductVariant "1" -- "*" Inventory
  Inventory "1" -- "*" StockMovement
  User "1" -- "0..1" Cart
  Cart "1" -- "*" CartItem
  ProductVariant "1" -- "*" CartItem
  User "1" -- "*" Order
  Order "1" -- "*" OrderItem
  ProductVariant "1" -- "*" OrderItem
  Order "1" -- "*" Payment
  Order "1" -- "0..1" Shipment
  User "1" -- "*" Review
  Product "1" -- "*" Review
  User "1" -- "*" Conversation
  Conversation "1" -- "*" ChatMessage
  MiningRun "1" -- "*" FrequentItemset
  MiningRun "1" -- "*" AssociationRule
  MiningRun "1" -- "*" SequentialPattern
  User "1" -- "*" RecommendationEvent
```

### 6.1 Module và trách nhiệm

| Module | Trách nhiệm |
|---|---|
| Authentication | Đăng ký, đăng nhập, phiên, xác thực |
| User & Access | Hồ sơ, địa chỉ, vai trò, quyền |
| Catalog | Danh mục, thương hiệu, sản phẩm, biến thể, ảnh |
| Inventory | Kho, tồn, giữ hàng, nhập/xuất/điều chỉnh |
| Cart | Giỏ hàng |
| Order | Đơn hàng, chi tiết, trạng thái, lịch sử |
| Payment | Giao dịch, xác minh, hoàn tiền |
| Promotion | Mã giảm giá và điều kiện |
| Shipping | Vận đơn |
| Review & After-sales | Đánh giá, đổi trả, bảo hành |
| AI & Knowledge | Chatbot, tool calling, RAG, so sánh |
| Pattern Mining | Chuẩn bị dữ liệu, chạy SPMF, lưu kết quả |
| Recommendation | Chọn/xếp hạng gợi ý |
| Analytics | Báo cáo bán hàng và hành vi |

### 6.2 Quy tắc phụ thuộc
1. Module giao tiếp qua service/interface công khai hoặc event.
2. Không truy cập repository nội bộ của module khác.
3. Tránh phụ thuộc vòng tròn.
4. Ghi nhận event như `OrderPaid`, `OrderCancelled`, `InventoryAdjusted`.
5. Pattern Mining chỉ đọc dữ liệu đã chuẩn hóa, không sửa giao dịch.
6. Recommendation phải lọc sản phẩm ngừng bán/hết hàng.
7. API nhạy cảm phải kiểm tra quyền ở backend.

---

## 7. Business Rules

| Mã | Quy tắc |
|---|---|
| BR-01 | Email tài khoản duy nhất. |
| BR-02 | SKU biến thể duy nhất. |
| BR-03 | Không đặt vượt số lượng có thể bán. |
| BR-04 | Backend tính lại giá, phí và khuyến mãi ở checkout. |
| BR-05 | OrderItem lưu snapshot tên, SKU, giá tại thời điểm mua. |
| BR-06 | Redirect trình duyệt không chứng minh thanh toán thành công. |
| BR-07 | Webhook xác minh chữ ký/giao dịch và xử lý idempotent. |
| BR-08 | Customer chỉ xem/thao tác đơn hàng của chính mình. |
| BR-09 | Staff chỉ thao tác theo quyền được cấp. |
| BR-10 | Thay đổi tồn kho phải có lý do và lịch sử. |
| BR-11 | Đơn hủy, đơn thử nghiệm và giao dịch không hợp lệ bị loại khỏi dataset theo quy tắc đã thống nhất. |
| BR-12 | Dataset khai phá phải giảm thiểu/ẩn danh định danh khách hàng; không xuất PII sang SPMF. |
| BR-13 | Mỗi lần chạy SPMF lưu thời gian, dataset, thuật toán, tham số và trạng thái. |
| BR-14 | Không dùng luật support quá thấp/chất lượng kém để gợi ý. |
| BR-15 | Association rule là tương quan, không phải quan hệ nhân quả. |
| BR-16 | Sequential pattern phải giữ đúng thứ tự giao dịch theo thời gian của từng khách. |
| BR-17 | Kết quả khai phá cần được kiểm tra/duyệt trước khi bật trên website. |
| BR-18 | AI không tự thay đổi giá, tồn kho, đơn hàng hoặc thanh toán. |
| BR-19 | Trạng thái đơn và thanh toán độc lập. |
| BR-20 | AI/SPMF lỗi không làm dừng chức năng mua hàng cốt lõi. |

---

## 8. Yêu cầu phi chức năng

| Nhóm | Yêu cầu |
|---|---|
| Bảo mật | Xác thực/phân quyền backend; băm mật khẩu; kiểm tra quyền sở hữu; bảo vệ secret |
| Riêng tư | Giảm thiểu PII; ẩn danh dataset; chính sách lưu/xóa hội thoại |
| Tin cậy | Xử lý callback lặp, giao dịch đồng thời, lỗi provider |
| Hiệu năng | Phân trang; tác vụ SPMF chạy nền, không chặn request mua hàng |
| Bảo trì | Module rõ trách nhiệm; có log, test và tài liệu API |
| Mở rộng | Có thể thay thuật toán hoặc tách tiến trình mining |
| Khả dụng | AI/SPMF lỗi không làm ngừng catalog/cart/checkout |
| Minh bạch | Có thể giải thích gợi ý bằng luật/mẫu và chỉ số |
| Quan sát | Theo dõi thời gian chạy, số giao dịch, số mẫu/luật, lỗi, lần cập nhật |

---

## 9. Định hướng tích hợp SPMF

### 9.1 Mục tiêu thuật toán

| Bài toán | Hướng thuật toán | Ý nghĩa |
|---|---|---|
| Frequent Itemset Mining | Apriori hoặc FP-Growth | Tìm nhóm sản phẩm thường cùng xuất hiện trong đơn |
| Association Rules | Sinh luật từ frequent itemsets | Luật A ⇒ B, có support/confidence/lift |
| Sequential Pattern Mining | PrefixSpan | Tìm chuỗi mua theo thứ tự thời gian |

### 9.2 Pipeline
1. Lấy đơn hàng trong khoảng thời gian đã chọn.
2. Loại đơn hủy, đơn thử nghiệm và đơn không đạt điều kiện.
3. Chuẩn hóa mã sản phẩm; thống nhất phân tích theo Product hay ProductVariant.
4. Itemset: mỗi đơn là một transaction chứa các item.
5. Sequential: mỗi khách hàng là một sequence gồm các transaction theo timestamp.
6. Ẩn danh khách hàng; không đưa email/số điện thoại/tên vào file.
7. Chạy SPMF theo tham số đã cấu hình.
8. Kiểm tra kết quả, lưu MiningRun và các mẫu/luật.
9. Admin duyệt kết quả.
10. Recommendation đọc luật hợp lệ và kiểm tra giá/tồn hiện tại trước khi hiển thị.

### 9.3 Nguyên tắc tích hợp
- Tạo `PatternMiningService`/`SPMFAdapter` riêng.
- Chạy theo lịch hoặc yêu cầu Admin; không chạy mỗi lần khách mở trang.
- Lưu lần chạy, thuật toán, tham số, dataset window, trạng thái và output.
- Có trạng thái `Queued`, `Running`, `Succeeded`, `Failed`, `Cancelled`.
- Giới hạn thời gian, dung lượng và hỗ trợ retry.
- Đánh giá support, confidence, lift, số giao dịch và độ mới; confidence cao không chứng minh nhân quả.
- Nếu dữ liệu ít, báo “chưa đủ dữ liệu” thay vì tạo gợi ý không có căn cứ.
- Kiểm tra giấy phép SPMF và nghĩa vụ phân phối trước khi chọn cách nhúng thư viện.

---

## 10. API cấp cao dự kiến

| Nhóm | Endpoint gợi ý |
|---|---|
| Auth | `POST /api/v1/auth/register`, `/login`, `/logout`, `/forgot-password`, `/reset-password` |
| User | `GET/PUT /api/v1/users/me`, `/addresses` |
| Catalog | `GET /api/v1/products`, `/products/{id}`, `/categories`, `/brands` |
| Cart | `GET /api/v1/cart`, `POST /api/v1/cart/items`, `PUT/DELETE /api/v1/cart/items/{id}` |
| Orders | `POST /api/v1/orders`, `GET /api/v1/orders`, `/orders/{id}`, `/orders/{id}/cancel` |
| Payment | `POST /api/v1/payments`, `POST /api/v1/payments/webhook` |
| Admin | `/api/v1/admin/products`, `/inventory`, `/orders`, `/users`, `/roles`, `/promotions` |
| AI | `POST /api/v1/ai/chat`, `/compare`, `GET /api/v1/ai/search` |
| Recommendation | `GET /api/v1/recommendations`, `/products/{id}/frequently-bought-together` |
| Mining | `POST /api/v1/admin/mining-runs`, `GET /api/v1/admin/mining-runs`, `/mining-runs/{id}/results`, `PUT /api/v1/admin/mining-rules/{id}/status` |
| Analytics | `GET /api/v1/admin/analytics/sales`, `/customer-patterns`, `/products` |

Đây là endpoint định hướng; request/response, quyền, phân trang và mã lỗi cần được chốt trong API Specification.

---

## 11. Kiểm thử và tiêu chí nghiệm thu

| Mã | Tình huống | Kết quả mong đợi |
|---|---|---|
| TC-01 | Đăng ký email trùng | Từ chối |
| TC-02 | Đăng nhập sai mật khẩu | Không cấp phiên |
| TC-03 | Guest gọi API Admin | Bị từ chối |
| TC-04 | Customer xem đơn người khác | Bị từ chối |
| TC-05 | Đặt vượt tồn | Không tạo đơn hợp lệ |
| TC-06 | Giá thay đổi trước checkout | Backend tính lại |
| TC-07 | Hai khách mua sản phẩm cuối cùng | Không bán vượt tồn |
| TC-08 | Webhook thanh toán lặp | Không ghi nhận hai lần |
| TC-09 | Webhook sai chữ ký | Không cập nhật thành công |
| TC-10 | AI trả lời giá | Khớp Catalog hiện tại |
| TC-11 | AI Provider lỗi | Mua hàng cốt lõi vẫn hoạt động |
| TC-12 | Staff thao tác ngoài quyền | Từ chối và ghi log |
| TC-13 | Đơn hủy lọt vào dataset | Bị loại theo quy tắc |
| TC-14 | Dataset chứa PII | Pipeline loại bỏ/ẩn danh |
| TC-15 | SPMF chạy với dữ liệu rỗng | Báo không đủ dữ liệu |
| TC-16 | Chạy lại cùng job | Không phát sinh kết quả trùng ngoài ý muốn |
| TC-17 | Luật gợi ý sản phẩm hết hàng | Recommendation loại sản phẩm |
| TC-18 | PrefixSpan xử lý chuỗi | Giữ đúng thứ tự thời gian |
| TC-19 | Admin tắt luật | Website ngừng dùng luật |
| TC-20 | Mining job thất bại | Có trạng thái lỗi/log/retry |

---

## 12. Các quyết định team cần xác nhận

1. Guest có được checkout hay bắt buộc đăng nhập?
2. Thanh toán COD, online hay cả hai?
3. Một kho hay nhiều kho?
4. Staff được sửa catalog hay chỉ xử lý kho/đơn?
5. Đổi trả/bảo hành có thuộc MVP không?
6. Chatbot phục vụ Guest và Customer hay chỉ Customer?
7. Giữ hàng bao lâu khi chờ thanh toán?
8. Đơn nào được tính vào dataset SPMF?
9. SPMF phân tích theo Product hay ProductVariant?
10. Có dùng dữ liệu giả lập cho demo không và phải gắn nhãn thế nào?
11. Recommendation dùng lịch sử mua hay cả lượt xem/click?
12. Ai duyệt luật/mẫu trước khi bật trên website?

---

## 13. Checklist bàn giao

### Phân tích
- [ ] Chốt MVP và phase mở rộng.
- [ ] Xác nhận Actors, quyền và Use Case.
- [ ] Duyệt business rules.
- [ ] Chốt tiêu chí dữ liệu giao dịch cho SPMF.

### Thiết kế
- [ ] Duyệt module boundary và Domain Model.
- [ ] Duyệt luồng checkout, thanh toán, AI, SPMF.
- [ ] Chốt API contract.
- [ ] Chốt chính sách ẩn danh và lưu dữ liệu.

### Phát triển
- [ ] Mỗi Use Case được tách thành Epic/Story/Task.
- [ ] Mỗi task có Owner, Estimate, Dependency, Acceptance Criteria.
- [ ] Có quy ước Git, code review, môi trường dev/test.
- [ ] Có test cho các luồng quan trọng.

### Nghiệm thu
- [ ] Test phân quyền, mua hàng, thanh toán, tồn kho.
- [ ] Test AI fallback và độ đúng dữ liệu.
- [ ] Test SPMF pipeline, job và chất lượng kết quả.
- [ ] Có hướng dẫn cài đặt, vận hành và demo.
