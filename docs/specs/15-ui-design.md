# 15 - Thiết kế Giao diện Người dùng & Nguyên mẫu Tương tác (UI/UX Design & Interactive Prototype)

> **Học phần**: IT3120 — Phân tích và Thiết kế Hệ thống Thông tin (HUST)  
> **Phụ trách chính**: Đỗ Duy Đức *(TV6 — UI/UX Designer & Prototype Specialist)* phối hợp cùng 07 thành viên *(mỗi thành viên sở hữu 01 màn hình lõi UC01..UC07)*  
> **Phạm vi nghiệp vụ**: Hệ thống Quản lý Vật tư và Kho hàng Nội bộ Tổ chức — **Tuyệt đối không có giá bán, khách hàng hay hóa đơn thương mại**.  
> **Nguyên mẫu tương tác (Offline HTML5/CSS3/JS)**: 👉 **[Mở Interactive Prototype (`prototype/index.html`)](../../prototype/index.html)**

---

## 1. Cơ sở Lý thuyết và Nguyên tắc Thiết kế (Chuẩn IT3120)

Theo giáo trình **IT3120 - Thiết kế Giao diện (`20222-ThietKeGiaoDien.pdf`)**, việc thiết kế giao diện chuyển tiếp trực tiếp từ:
1. **Đặc tả Ca sử dụng (`03-use-case-specs.md`) & Ca sử dụng Thực tế (`20-real-use-cases.md`)**: Xác định trường nhập liệu, ràng buộc kiểm tra đầu vào và đầu ra cho từng nền tảng (Web Desktop & PDA di động).
2. **Sơ đồ Tuần tự Hệ thống (`07-ssd.md`) & Hợp đồng Thông điệp (`21-message-contracts-and-methods.md`)**: Ánh xạ 1-1 giữa sự kiện giao diện người dùng (Events) và các REST API/phương thức nghiệp vụ.
3. **Ngôn ngữ mô hình hóa luồng tương tác IFML (Interaction Flow Modeling Language)**: Tổ chức phân vùng (`ViewContainer`), thành phần hiển thị (`ViewComponent`: `<<List>>`, `<<Details>>`, `<<Form>>`, `<<Modal>>`), ngữ cảnh vai trò (`UserRole` / `Device`) và luồng điều hướng (`<<WebNavigationFlow>>`).

### 6 Nguyên tắc Thiết kế Cốt lõi áp dụng
- **Quy tắc 3 lần kích chuột**: Từ `Dashboard Tổng quan`, mọi chức năng của `UC01..UC07` đều tiếp cận trong ≤ 2–3 thao tác chuột hoặc 1 tổ hợp phím tắt (`Alt + 1..9`).
- **Hạn chế lỗi thao tác**: Vô hiệu hóa nút bấm khi chưa đạt điều kiện (ví dụ: khóa nút `Xuất kho` khi kho đang `dangKhoaKiemKe` — `BR23`; yêu cầu lý do ≥ 10 ký tự khi từ chối — `BR37`; cảnh báo ngay khi vượt hạn mức phòng ban — `BR35`).
- **Nhận biết nội dung**: Hiển thị rõ Breadcrumb/Tiêu đề màn hình, vai trò RBAC hiện tại, trạng thái khóa kiểm kê của kho trên Sidebar và thông báo Toast phản hồi tức thời.
- **Nhất quán**: Đồng bộ màu trạng thái, vị trí nút hành động chính (bên phải), căn lề phải các cột số lượng, font monospace cho toàn bộ mã định danh (`VT-*`, `YCCP-*`, `PNK-*`, `PXK-*`, `PKK-*`).

---

## 2. Hệ thống Thiết kế (Design System Tokens)

### 2.1 Bảng màu (Color Palette)
| Token | Giá trị Hex | Vai trò sử dụng |
|:--|:--:|:--|
| `--primary` | `#1E3A8A` | Màu thương hiệu chính (Header accents, Nút hành động chính, Active state) |
| `--primary-hover` | `#1E40AF` | Trạng thái hover của nút chính |
| `--accent` | `#2563EB` | Đường viền focus input, chỉ báo đang chọn |
| `--bg-canvas` | `#F1F5F9` | Nền vùng làm việc tổng thể |
| `--bg-surface` | `#FFFFFF` | Nền Card, Table, Form, Modal |
| `--bg-sidebar` | `#0F172A` | Thanh điều hướng bên trái (Dark Slate Enterprise) |
| `--text-primary` | `#0F172A` | Văn bản tiêu đề và nội dung chính |
| `--text-secondary` | `#475569` | Nhãn trường dữ liệu và mô tả phụ |
| `--border` | `#E2E8F0` | Đường kẻ bảng và viền card |

### 2.2 Nhãn trạng thái ngữ nghĩa (Status Badges)
| Trạng thái nghiệp vụ | Màu chữ | Màu nền | Viền |
|:--|:--:|:--:|:--:|
| `DA_DUYET`, `DA_XAC_NHAN`, `HOAT_DONG`, `DANG_SU_DUNG`, `DA_CHOT`, `KHOP` | `#15803D` | `#DCFCE7` | `#86EFAC` |
| `CHO_DUYET`, `DANG_THUC_HIEN`, `CANH_BAO_HAN_MUC`, `THUA` | `#B45309` | `#FEF3C7` | `#FCD34D` |
| `TU_CHOI`, `TON_THAP`, `HET_HANG`, `BI_KHOA`, `THIEU`, `KHOA_KIEM_KE` | `#B91C1C` | `#FEE2E2` | `#FCA5A5` |
| `DUYET_MOT_PHAN`, `CHUYEN_KHO`, `MOI_TAO` | `#0369A1` | `#E0F2FE` | `#7DD3FC` |
| `HOAN_THANH` | `#6D28D9` | `#EDE9FE` | `#DDD6FE` |
| `DA_HUY`, `NGUNG_SU_DUNG` | `#475569` | `#F1F5F9` | `#CBD5E1` |

### 2.3 Kiểu chữ & Khoảng cách (Typography & Spacing)
- **Font chữ không chân (UI Sans)**: `'Segoe UI', system-ui, -apple-system, Roboto, Arial, sans-serif` (0% phụ thuộc CDN ngoài, chạy hoàn toàn offline).
- **Font đơn cách (Monospace)**: `'Cascadia Mono', 'Consolas', 'Courier New', monospace` dùng cho mã vật tư, mã phiếu, số CCCD, số lượng đối soát.
- **Thang chữ**: Page H1 `21px/700`, Card Title `14.5px/700`, Body `13.5px/400`, Table Header `11.5px/700 uppercase`, Badge `11.5px/600`.
- **Hệ lưới & Khoảng cách (4px Grid)**: Topbar cao `60px`, Sidebar rộng `268px` (Desktop), padding nội dung `22px 24px`, bo góc card `10px`, vùng chạm PDA tối thiểu `44×44px`.

---

## 3. Sơ đồ Điều hướng Cửa sổ Giao diện (Window Navigation Diagram)

Sơ đồ dưới đây mô tả đầy đủ luồng điều hướng từ màn hình `SCR-00: Đăng nhập & Xác thực JWT` qua `SCR-HUB: Dashboard Tổng quan` đến toàn bộ **07 Ca sử dụng cốt lõi (`UC01..UC07`)**, `SCR-PDA: Chế độ Quét mã vạch` và `SCR-PRINT: In Phiếu / Xuất Excel & PDF` kèm điều kiện bảo vệ vai trò RBAC:

![Sơ đồ Điều hướng Giao diện](../diagrams/ui-navigation-diagram.png)

> Mã nguồn PlantUML: [ui-navigation-diagram.puml](../plantuml/ui-navigation-diagram.puml)

---

## 4. Ma trận Hiển thị Menu theo Vai trò RBAC (04 Roles)

Hệ thống áp dụng kiểm soát hiển thị ngay từ tầng giao diện (Sidebar lọc động + Vô hiệu hóa thao tác ghi) khớp với [Ma trận RBAC](./17-functional-model.md#ma-trận-phân-quyền-theo-vai-trò-rbac):

| Màn hình / Phân hệ | Admin (`ROLE_ADMIN`)<br>*Vũ Hòa Bình* | Quản lý kho (`ROLE_WAREHOUSE_MGR`)<br>*Nguyễn Trung Ngân* | Đại diện Phòng ban (`ROLE_DEPT_STAFF`)<br>*Lý Công Hiếu* | Thủ kho (`ROLE_WAREHOUSE_STAFF`)<br>*Hoàng Trọng Đức Anh* |
|:--|:--:|:--:|:--:|:--:|
| **SCR-HUB:** Dashboard Tổng quan | Toàn hệ thống | Toàn kho & Hàng đợi | Phạm vi Phòng ban | Phạm vi Vận hành kho |
| **SCR-01 (UC01):** Quản trị Người dùng & RBAC | ✅ **Toàn quyền (R/W)** | 🔒 Khóa ẩn | 🔒 Khóa ẩn | 🔒 Khóa ẩn |
| **SCR-02 (UC02):** Danh mục & Hồ sơ Vật tư | 👁️ Chỉ xem | ✅ **Toàn quyền (R/W)** | 👁️ Tra cứu VT | 👁️ Tra cứu VT & Kệ |
| **SCR-03 (UC03):** Lập & Theo dõi Yêu cầu | 🔒 Khóa ẩn | 🔒 Khóa ẩn | ✅ **Tạo & Hủy YC** | 🔒 Khóa ẩn |
| **SCR-04 (UC04):** Thẩm định & Duyệt Yêu cầu | 🔒 Khóa ẩn | ✅ **Duyệt / Từ chối** | 🔒 Khóa ẩn | 🔒 Khóa ẩn |
| **SCR-05 (UC05):** Nhập kho & Điều chuyển | 🔒 Khóa ẩn | 👁️ Giám sát & Duyệt ĐC | 🔒 Khóa ẩn | ✅ **Lập phiếu & Gán kệ** |
| **SCR-06 (UC06):** Xuất kho & Bàn giao | 🔒 Khóa ẩn | 👁️ Giám sát cấp phát | ✍️ **Ký nhận biên bản** | ✅ **Xuất kho & Bàn giao** |
| **SCR-07 (UC07):** Kiểm kê & Báo cáo X-N-T | 👁️ Xem Báo cáo XNT | ✅ **Chủ trì & Cân bằng** | 🔒 Khóa ẩn | 📝 **Kiểm đếm thực tế** |
| **SCR-PDA:** Chế độ PDA Quét mã vạch | 🔒 Khóa ẩn | 👁️ Kiểm tra/Đếm | 🔒 Khóa ẩn | ✅ **Quét Nhập/Xuất/Đếm** |

---

## 5. Đặc tả Phím tắt & Thiết bị Đọc Mã vạch (Đáp ứng NFR10)

| Phím tắt / Đầu vào | Chức năng thực thi | Áp dụng tại |
|:--|:--|:--|
| `Alt + 1` .. `Alt + 8` | Chuyển nhanh giữa Dashboard (`Alt+1`) và `UC01..UC07` (`Alt+2..8`) | Toàn hệ thống (tôn trọng RBAC) |
| `Alt + 9` | Mở nhanh chế độ **PDA Quét mã vạch (390px)** | Thủ kho / Quản lý kho |
| `Ctrl + K` | Focus ngay vào ô Tìm kiếm đa tiêu chí Mã/Tên/Quy cách vật tư | `UC02` & Tra cứu nhanh |
| `F2` | Focus ô nhập **Barcode/QR** — hỗ trợ máy quét *Keyboard Wedge* gửi chuỗi mã + `Enter` để tự động thêm dòng hoặc cộng `+1` số lượng | `UC05`, `UC06`, `UC07`, `SCR-PDA` |
| `Ctrl + P` | Mở chế độ in chuẩn hóa (ẩn Sidebar/Topbar, hiển thị mẫu Phiếu/Biên bản ký 2 bên) | `SCR-PRINT` |
| `Esc` | Đóng Modal / Hủy hộp thoại xác nhận đang mở | Toàn hệ thống |

---

## 6. Thiết kế Chi tiết & Wireframe cho Toàn bộ Hệ thống (Dashboard + 07 UCs + PDA)

### 6.0 Màn hình `SCR-HUB`: Dashboard Tổng quan
```
+---------------------------------------------------------------------------------------------------+
| [WMS G8] HỆ THỐNG QUẢN LÝ VẬT TƯ & KHO HÀNG NỘI BỘ  [Alt+1..9|F2]  [Vai trò: Quản lý kho ▼] [🔔2] |
+---------------------------------------------------------------------------------------------------+
| [SIDEBAR RBAC]         | DASHBOARD TỔNG QUAN KHO & VẬT TƯ NỘI BỘ       [+ Thẩm định (2)]          |
|                        +--------------------------------------------------------------------------+
| > Dashboard            | +---------------+ +---------------+ +---------------+ +----------------+ |
|   UC01 (Khóa)          | | LOẠI VẬT TƯ   | | TỔNG TỒN KHO  | | CẢNH BÁO ĐỎ   | | CHỜ PHÊ DUYỆT  | |
|   UC02 Danh mục VT     | | 6 loại VT     | | 264 đơn vị    | | 2 cảnh báo    | | 2 phiếu mới    | |
|   UC03 (Khóa)          | +---------------+ +---------------+ +---------------+ +----------------+ |
|   UC04 Thẩm định (2)   |                                                                          |
|   UC05 Nhập kho        | [ CẢNH BÁO VẬT TƯ DƯỚI NGƯỠNG AN TOÀN ] | [ HÀNG ĐỢI YÊU CẦU CẤP PHÁT ] |
|   UC06 Xuất kho (1)    | | Kho       | Mã VT      | Tồn | Min  | | Mã YC         | PB    | TT    | |
|   UC07 Kiểm kê & BC    | | KHO-HN-01 | VT-CAP-LAN |  4  |  8   | | YCCP-2026-001 | CNTT  | DUYỆT | |
|   PDA Mã vạch          | | KHO-HN-02 | VT-MUC-IN  |  8  | 10   | | YCCP-2026-002 | KHTC  | CHỜ   | |
+---------------------------------------------------------------------------------------------------+
```
- **Thành phần IFML**: `<<ViewContainer>> DashboardPage` chứa `<<List>> LowStockAlertList`, `<<List>> PendingRequestQueue`, `<<List>> RecentStockCardLedger`.

---

### 6.1 Màn hình `SCR-01` (`UC01`): Quản trị Người dùng & Phân quyền RBAC *(Owner: Vũ Hòa Bình)*
- **Bố cục 4 Tab chức năng**: `Nhân sự & Tài khoản` | `Phòng ban & Hạn mức` | `Ma trận 4 Vai trò & Quyền` | `Nhật ký Kiểm toán (AuditLog)`.
- **Trường dữ liệu & Kiểm tra hợp lệ**:
  - `ma_nv` (tự sinh `NVxxx`), `ho_ten` (bắt buộc), `email` & `cccd` (duy nhất toàn hệ thống — **BR39**), `ma_phong_ban` (`PB-HCTH`, `PB-KHTC`, `PB-CNTT`, `PB-QLKH` — **BR30**), `ten_dang_nhap` (duy nhất), `mat_khau_hash` (băm BCrypt — **BR01**, đổi lần đầu — **BR40**).
  - Thao tác `Gán Vai trò` (`ROLE_ADMIN`, `ROLE_WAREHOUSE_MGR`, `ROLE_DEPT_STAFF`, `ROLE_WAREHOUSE_STAFF`) và `Khóa / Mở khóa tài khoản` (**BR03**) tự động ghi dòng mới vào `audit_log` (**BR08**).

---

### 6.2 Màn hình `SCR-02` (`UC02`): Danh mục Phân cấp & Hồ sơ Vật tư, Thiết bị *(Owner: Nguyễn Trung Ngân)*
```
+---------------------------------------------------------------------------------------------------+
| UC02: QUẢN LÝ DANH MỤC & HỒ SƠ VẬT TƯ, THIẾT BỊ                         [+ Thêm Vật tư Mới]      |
+-------------------------------+-------------------------------------------------------------------+
| CÂY DANH MỤC (2 CẤP)          | LƯỚI VẬT TƯ & TỒN KHO  [Tìm Mã/Tên/Quy cách (Ctrl+K)..........]   |
| • Tất cả Vật tư (6)           | +-------------+-----------------------+------+-----+------+-----+ |
| ▸ Thiết bị tin học (DM-TBTH)  | | Mã VT       | Tên Vật tư            | Tổng | Dự  | Min/ | Kệ  | |
|   ↳ Phụ kiện (DM-PHUKIEN)     | | VT-DELL-OPT | Dell OptiPlex         |  25  | 10  | 5/40 | A1-1| |
| ▸ Vật tư tiêu hao (DM-VTTH)   | | VT-CAP-LAN  | Cáp Cat6 (Đỏ: 4 <= 8) |   4  |  6  | 8/30 | A1-2| |
|   ↳ Giấy & VPP (DM-GIAY)      | +-------------+-----------------------+------+-----+------+-----+ |
+-------------------------------+-------------------------------------------------------------------+
```
- **Trường dữ liệu & Kiểm tra hợp lệ**:
  - Cây danh mục kiểm tra không tạo vòng lặp cha-con (**BR11**) và không xóa danh mục đang chứa vật tư (**BR12**).
  - Hồ sơ vật tư: `ma_vt` (duy nhất — **BR04**, khóa sửa sau khi lưu hành — **BR07**), `ten_vt`, `don_vi_tinh`, `quy_cach`, `nguong_toi_thieu` Min ≥ 0 (**BR06**), `nguong_toi_da` Max > Min (**INV-04**), `vi_tri_mac_dinh` (`day_ke-ke-tang-o_ke`), `trang_thai` (`DANG_SU_DUNG` / `NGUNG_SU_DUNG` — xóa mềm **BR09**).

---

### 6.3 Màn hình `SCR-03` (`UC03`): Lập & Theo dõi Yêu cầu Cấp phát Vật tư *(Owner: Lý Công Hiếu)*
- **Bố cục Chia 2 Cột**: Cột trái `Biểu mẫu Khởi tạo Phiếu Yêu cầu`; Cột phải `Bảng Theo dõi Tiến độ Phiếu`.
- **Trường dữ liệu & Phản hồi thông minh**:
  - `ma_yeu_cau` (tự sinh `YC-YYYYMMDD-XXX` — **BR32**), `ma_phong_ban`, `muc_dich_su_dung` (bắt buộc — **BR33**), `ngay_mong_muon_nhan` (≥ ngày lập — **BR36**), `ma_vt` + `so_luong_yeu_cau` (> 0 — **BR34**).
  - **Cảnh báo Định mức Kỳ thời gian thực (`BR35`)**: Ngay khi nhập số lượng, giao diện hiển thị Banner tổng hợp `Hạn mức kỳ | Đã đề xuất | Còn lại` và tô vàng cảnh báo nếu số lượng đề xuất vượt hạn mức còn lại.
  - Cho phép hủy yêu cầu khi đang ở trạng thái `CHO_DUYET`.

---

### 6.4 Màn hình `SCR-04` (`UC04`): Thẩm định & Phê duyệt Yêu cầu Cấp phát *(Owner: Phạm Duy Hiếu)*
- **Bố cục Master-Detail**: Danh sách hàng đợi phiếu `CHO_DUYET` bên trái; Chi tiết đối soát tồn kho & quyết định phê duyệt bên phải.
- **Tương tác nghiệp vụ**:
  - Đối soát trực tiếp `Tồn Kho khả dụng (KHO-HN-01)` cạnh `SL Yêu cầu` và ô nhập `SL Duyệt cấp phát` (**BR21**, **BR38**).
  - **3 nút quyết định**: `Duyệt Toàn phần (100%)`, `Duyệt Một phần` (cập nhật trạng thái `DUYET_MOT_PHAN`), và `Từ chối` (mở `<<Modal>>` bắt buộc nhập lý do tối thiểu **10 ký tự** kèm bộ đếm ký tự trực tiếp — **BR37**).
  - Khi phê duyệt, hệ thống tự động đẩy lệnh xuất kho sang `UC06` và gửi thông báo SMTP giả lập.

---

### 6.5 Màn hình `SCR-05` (`UC05`): Quản lý Nhập kho & Điều chuyển Vật tư *(Owner: Hoàng Trọng Đức Anh)*
```
+---------------------------------------------------------------------------------------------------+
| UC05: LẬP PHIẾU NHẬP KHO & ĐIỀU CHUYỂN NỘI BỘ                       [Lưu & Ghi Thẻ kho (ACID)]    |
+---------------------------------------------------------------------------------------------------+
| Mã phiếu: [ PNK-2026-102 ] (BR13)     Nguồn nhập (BR14): [ Điều chuyển nội bộ giữa 2 kho ▼ ]      |
| Kho nhận: [ KHO-HN-01 - Kho Vật tư Tổng ▼ ]   Kho nguồn (BR25): [ KHO-HN-02 - Kho Dự phòng ▼ ]    |
| Vật tư:   [ VT-DELL-OPT - Máy tính Dell ▼ ]   SL Thực nhận (>0): [ 10 ]   Vị trí kệ: [ VT-HN-A1-1]|
| Ghi chú:  [ Đã kiểm đếm đủ quy cách, nguyên niêm phong                                          ] |
+---------------------------------------------------------------------------------------------------+
| LỊCH SỬ PHIẾU NHẬP KHO (PNK) & IN PHIẾU CHUẨN                                                     |
| | PNK-2026-101 | KHO-HN-01 | PHAN_BO_CAP_TREN | VT-DELL-OPT +20 (A1-1), LOGI +50 (A1-2)| [In PNK]|
+---------------------------------------------------------------------------------------------------+
```
- **Lưu ý quan trọng**: Đây chính là màn hình cho **UC05** *(đã sửa lỗi đánh số cũ ghi nhầm UC06)*.
- **Kiểm soát giao dịch**: Chặn nhập vào kho đang khóa kiểm kê (**BR27**); với nguồn `CHUYEN_KHO_DEN`, kiểm tra tồn kho nguồn đủ số lượng điều chuyển (**BR25**) và ghi đồng thời 2 bút toán trừ nguồn + cộng đích vào bảng `ton_kho` và `the_kho` trong 1 Transaction ACID (**BR18**).

---

### 6.6 Màn hình `SCR-06` (`UC06`): Quản lý Xuất kho & Bàn giao Cấp phát *(Owner: Đỗ Duy Đức)*
```
+---------------------------------------------------------------------------------------------------+
| UC06: XUẤT KHO & BÀN GIAO CẤP PHÁT (Kế thừa YCCP-2026-001 đã duyệt - BR22)                        |
+---------------------------------------------------------------------------------------------------+
| [!] Banner đỏ tự động hiển thị nếu KHO-HN-01 đang bị khóa kiểm kê (BR23) -> Khóa nút Xuất kho!    |
| +-------------+----------+--------------+----------+--------------+                                 |
| | Mã VT       | Vị trí   | Tồn khả dụng | SL Duyệt | SL Thực xuất |                                 |
| | VT-DELL-OPT | A1-1     | 25 Bộ        | 5        | [ 5 ]        |                                 |
| | VT-LOGI-M331| A1-2     | 50 Chiếc     | 5        | [ 5 ]        |                                 |
| +-------------+----------+--------------+----------+--------------+                                 |
|                                              [Xuất kho & Ký Biên bản Bàn giao (2 bên)]   [In PXK] |
+---------------------------------------------------------------------------------------------------+
```
- **Lưu ý quan trọng**: Đây chính là màn hình cho **UC06** *(đã sửa lỗi đánh số cũ ghi nhầm UC07)*.
- **Kiểm soát giao dịch**:
  - **Chống xuất âm (`BR21`, `BR38`)**: Chặn xác nhận nếu `SL_ThucXuat > TonKho` hoặc `SL_ThucXuat > SL_Duyet`.
  - **Khóa kiểm kê (`BR23`)**: Vô hiệu hóa nút xuất kho khi `kho.dangKhoaKiemKe == true`.
  - **Ký Biên bản Bàn giao (`BienBanBanGiao`)**: Mở Modal xác nhận chữ ký 2 bên (Thủ kho bàn giao ↔ Đại diện Phòng ban nhận), trừ tồn nguyên tử (**BR24**), chuyển `YeuCauCapPhat` sang `HOAN_THANH`, và kích hoạt **Cảnh báo tồn thấp đỏ** ngay lập tức nếu `TonKho <= NguongToiThieu` (**BR06**).

---

### 6.7 Màn hình `SCR-07` (`UC07`): Kiểm kê Kho hàng & Báo cáo Thống kê *(Owner: Hồ Hà An Nam)*
- **Tab 1 — Phiên Kiểm kê Kho (`PKK-YYYY-XXX`)**:
  - Nút `Mở Đợt Kiểm kê & Khóa Kho`: Tạo phiên mới (**BR26** tối đa 1 phiên/kho), chụp ảnh tồn sổ sách (Snapshot) và đặt `dangKhoaKiemKe = true` (**BR27**).
  - Checkbox `Ẩn cột Sổ sách (Count Sheet mù)`: Phục vụ nhân viên kiểm đếm khách quan (F5.3).
  - Nhập `SL Thực tế` → Hệ thống tự tính `ChenhLech = SL_ThucTe - SL_SoSach` (`KHỚP` / `THỪA +x` / `THIẾU -x`), bắt buộc nhập giải trình khi `ChenhLech != 0` (**BR28**).
  - Nút `Phê duyệt & Tự sinh Phiếu Cân bằng`: Tự động sinh `PNK-CB-*` / `PXK-CB-*` (**BR29**), cập nhật tồn kho và mở khóa giao dịch kho.
- **Tab 2 — Báo cáo Xuất - Nhập - Tồn (X-N-T) & Thống kê Phòng ban**:
  - Bảng cân đối tuân thủ tuyệt đối công thức **BR41**: `Tồn cuối kỳ = Tồn đầu kỳ + Tổng Nhập - Tổng Xuất`.
  - Biểu đồ cột ngang cấp phát theo 4 phòng ban và nút kết xuất **Excel (`.csv`)** / **In PDF (`Ctrl+P`)**.

---

### 6.8 Màn hình `SCR-PDA`: Chế độ PDA Quét mã vạch Hiện trường *(Responsive 390px)*
- Thiết kế chuyên biệt cho thiết bị cầm tay Android độ rộng `390px` (nút chạm tối thiểu `44px`, font mã vạch rõ nét).
- Hỗ trợ 3 chế độ tác nghiệp tại kệ: `Nhập (UC05)`, `Xuất soạn hàng (UC06)`, `Kiểm đếm (UC07)`.
- Ô quét mã `F2` (hỗ trợ tia quét Keyboard Wedge gửi chuỗi mã + `Enter`) kèm các nút giả lập nhanh `VT-DELL-OPT`, `VT-MUC-IN`, `VT-CAP-LAN`, tích lũy danh sách quét và đồng bộ trực tiếp lên `KHO-HN-01`.

---

## 7. Hướng dẫn Chạy Thử Nguyên mẫu Tương tác (Interactive Prototype)

Nguyên mẫu tại [`prototype/index.html`](../../prototype/index.html) được xây dựng thành **1 tệp HTML5 + CSS3 + Vanilla JS hoàn chỉnh, 0% CDN ngoài**, mở trực tiếp trên trình duyệt bất kỳ (Chrome / Edge / Firefox) mà không cần mạng Internet hay máy chủ Backend:

1. Mở trực tiếp file `prototype/index.html` bằng trình duyệt.
2. Sử dụng hộp chọn **Vai trò RBAC** ở góc trên bên phải để chuyển đổi qua lại giữa 4 tác nhân (`Admin`, `Quản lý kho`, `Đại diện Phòng ban`, `Thủ kho`) và quan sát thanh Sidebar tự động lọc/khóa quyền tương ứng.
3. Chạy thử toàn bộ **Chuỗi nghiệp vụ liên hoàn End-to-End**:
   - Đóng vai `Đại diện Phòng ban` → vào `UC03` lập phiếu yêu cầu mới (kiểm tra cảnh báo vượt định mức `BR35`).
   - Đổi sang `Quản lý kho` → vào `UC04` duyệt toàn phần/một phần (hoặc thử từ chối dưới 10 ký tự để kiểm tra `BR37`).
   - Đổi sang `Thủ kho` → vào `UC06` xuất kho & ký biên bản bàn giao (quan sát Chuông cảnh báo đỏ nhảy số khi tồn giảm dưới ngưỡng), hoặc thử vào `UC05` nhập/điều chuyển kho và `PDA` quét mã `VT-DELL-OPT`.
   - Đổi sang `Quản lý kho` → vào `UC07` mở phiên kiểm kê (quan sát khóa kho tại `UC06` được kích hoạt tự động theo `BR27`), nhập chênh lệch & duyệt cân bằng để mở khóa kho, sau đó xem Báo cáo X-N-T và xuất file Excel (`.csv`).
