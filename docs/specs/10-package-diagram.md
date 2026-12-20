# 10 - Sơ đồ Gói và Kiến trúc Phân tầng (Package Diagram)

> **Học phần**: IT3120 - Phân tích và Thiết kế Hệ thống Thông tin — Đại học Bách Khoa Hà Nội (HUST)  
> **Đề tài**: Hệ thống Quản lý Vật tư và Kho hàng Nội bộ Tổ chức (Internal WMS — Nhóm 8)  
> **Tài liệu chuẩn tham chiếu**: `20222-KienTrucHeThong.pdf` (Slides 42–46)  
> **Phạm vi dữ liệu**: PostgreSQL 16 (`warehouse_db`, Port 5432, **23 bảng chuẩn hóa 3NF + 02 SQL Views + 10 Indexes** — không có nghiệp vụ mua bán thương mại).

---

## 1. Cơ sở Lý thuyết và Kiến trúc 5 Tầng

Theo giáo trình **IT3120 - Kiến trúc Hệ thống (System Architecture)**, **Biểu đồ gói (Package Diagram)** mô tả cách tổ chức logic các phần tử mô hình (lớp, giao diện, gói con) thành các khối có tính gắn kết cao (High Cohesion) và liên kết lỏng (Loose Coupling), sử dụng ký hiệu **thư mục có tai nhãn (`packageStyle folder`)** theo chuẩn UML 2.5.

Hệ thống áp dụng kiến trúc phân tầng **5 tầng chuẩn OOSAD** (tương ứng bố cục xếp chồng dọc trên sơ đồ):

1. **Tầng Giao diện Người dùng (HCI — Human-Computer Interaction Layer)**:
   - `com.warehouse.ui.web`: Các thành phần màn hình Web SPA & PDA responsive (`DashboardView`, `VatTuView`, `YeuCauCapPhatView`, `NhapXuatKhoView`, `KiemKeBaoCaoView`).
   - `com.warehouse.ui.controller`: Các REST/UI Controllers tiếp nhận HTTP Request, xác thực DTO đầu vào và điều phối xuống tầng dịch vụ (`AuthController`, `VatTuController`, `YeuCauCapPhatController`, `NhapKhoController`, `XuatKhoController`, `KiemKeController`).
2. **Tầng Miền Nghiệp vụ (PD — Problem Domain Layer)**:
   - `com.warehouse.service`: Các giao diện và lớp dịch vụ điều phối quy trình nghiệp vụ cốt lõi và ranh giới giao dịch ACID cho `UC01`–`UC07`.
   - 04 gói thực thể miền độc lập công nghệ: `domain.identity`, `domain.material`, `domain.allocation`, `domain.inventory`.
3. **Tầng Hạ tầng Vật lý (PA — Physical Architecture Layer)**:
   - `com.warehouse.infrastructure.security`: Cung cấp xác thực phiên phi trạng thái JWT (`JwtTokenProvider`), mã hóa mật khẩu (`BCryptPasswordEncoder`) và bộ lọc phân quyền RBAC (`RbacSecurityFilter`).
   - `com.warehouse.infrastructure.mail`: Gửi email thông báo duyệt cấp phát và cảnh báo tồn kho thấp qua SMTP TLS 587 (`SmtpEmailService`, `AlertTemplateBuilder`).
4. **Tầng Quản lý Dữ liệu (DM — Data Management Layer)**:
   - `com.warehouse.dam`: Trừu tượng hóa lưu trữ cố định thông qua mẫu **Data Access Management (DAM)** (`AbstractDAM<T, ID>` và các DAM cụ thể cho 23 bảng CSDL + 02 Views).
   - `com.warehouse.db`: Quản trị Connection Pool (`HikariConnectionPool`) và giao dịch ACID (`AcidTransactionManager`) kết nối PostgreSQL 16.
5. **Tầng Nền tảng Dùng chung (Foundation Layer)**:
   - `com.warehouse.foundation.exception`: Hệ thống ngoại lệ nghiệp vụ chuẩn (`BusinessException`, `InsufficientStockException`, `InventoryLockedException`).
   - `com.warehouse.foundation.util`: Tiện ích dùng chung (`BarcodeGenerator`, `DateTimeUtils`, `ValidationUtils`).

---

## 2. Quy tắc Phụ thuộc: `«import»` và `«access»` (IT3120 Slides 43–45)

Sơ đồ gói phân biệt rạch ròi hai khuôn mẫu phụ thuộc chuẩn UML 2.5 giữa các gói:

| Khuôn mẫu (Stereotype) | Ý nghĩa ngữ nghĩa UML 2.5 (Slide 43–45) | Áp dụng cụ thể trong Hệ thống Nhóm 8 |
|:--|:--|:--|
| **`«import»`** *(Nhập công khai / Public Import)* | Đưa các phần tử công khai của gói đích vào không gian tên của gói nguồn; các phần tử này **có thể nhìn thấy từ bên ngoài** gói nguồn (tính bắc cầu công khai). | - `ui.controller ..> service : «import»` (Controller sử dụng công khai các Service Interface & DTO)<br>- `service ..> domain.{identity, material, allocation, inventory} : «import»`<br>- `dam ..> domain.{identity, material, allocation, inventory} : «import»` (ánh xạ thực thể miền với bản ghi quan hệ) |
| **`«access»`** *(Truy cập riêng tư / Private Access)* | Đưa phần tử của gói đích vào gói nguồn ở chế độ **riêng tư**, **không thể nhìn thấy từ các gói bên ngoài** gói nguồn (chặn rò rỉ phụ thuộc). | - `ui.web ..> ui.controller : «access»`<br>- `service ..> dam : «access»` (ẩn chi tiết JDBC/SQL khỏi tầng Controller & HCI)<br>- `service ..> infrastructure.{security, mail} : «access»` (ẩn cơ chế JWT/SMTP khỏi UI)<br>- `dam ..> db : «access»` (ẩn cấu hình HikariCP/ACID khỏi Service)<br>- `ui.controller`, `service`, `db ..> foundation.* : «access»` |

### Nguyên tắc Phân tầng Bất biến (Acyclic Layering Rules)
- **Chỉ cho phép phụ thuộc một chiều từ trên xuống dưới**: `HCI` $\rightarrow$ `PD` $\rightarrow$ (`PA` & `DM`) $\rightarrow$ `Foundation`.
- **Cấm tuyệt đối Controller truy cập trực tiếp DAM/DAO**: Mọi tương tác dữ liệu từ `com.warehouse.ui.controller` bắt buộc đi qua `com.warehouse.service` (đảm bảo kiểm tra định mức, chống xuất âm và khóa kiểm kê).
- **Không có phụ thuộc vòng (No Circular Dependencies)**: Đồ thị phụ thuộc giữa 14 gói con là đồ thị có hướng không chu trình (DAG).

---

## 3. Ma trận Trách nhiệm CRUDE và Ánh xạ 23 Bảng 3NF + 02 Views (`warehouse_db`)

Tổng hợp ánh xạ từ **4 gói miền nghiệp vụ (PD)** sang các lớp **DAM** và toàn bộ **23 bảng chuẩn hóa 3NF + 02 SQL Views** trên PostgreSQL 16 (chi tiết DDL tại [13-database-design.md](./13-database-design.md) và [schema.sql](../../database/schema.sql)):

| Gói miền (PD Package) | Thực thể miền cốt lõi | Lớp DAM đại diện (`com.warehouse.dam`) | Các bảng PostgreSQL 16 ánh xạ (23 bảng 3NF + 02 Views) | UC liên quan | Thao tác CRUDE |
|:--|:--|:--|:--|:--:|:--|
| **`domain.identity`** | `PhongBan`, `NhanVien`, `TaiKhoan`, `VaiTro`, `Quyen`, `NhatKyKiemToan` | `PhongBanDAM`, `TaiKhoanDAM`, `NhanVienDAM`, `VaiTroQuyenDAM`, `NhatKyKiemToanDAM` | `phong_ban`, `nhan_vien`, `tai_khoan`, `vai_tro`, `tai_khoan_vai_tro`, `quyen`, `vai_tro_quyen`, `nhat_ky_kiem_toan` *(8 bảng)* | `UC01` | Create, Read, Update, Disable *(cấm xóa vật lý audit log)* |
| **`domain.material`** | `DanhMuc`, `VatTu` | `VatTuDAM`, `DanhMucDAM` | `danh_muc`, `vat_tu` *(2 bảng)* | `UC02` | Create, Read, Update, Soft-Delete (`NGUNG_SU_DUNG`) |
| **`domain.allocation`** | `YeuCauCapPhat`, `ChiTietYeuCau`, `LichSuPheDuyet` | `YeuCauCapPhatDAM`, `LichSuPheDuyetDAM` | `yeu_cau_cap_phat`, `chi_tiet_yeu_cau`, `lich_su_phe_duyet` *(3 bảng)* | `UC03`, `UC04` | Create, Read, Update, Cancel (`DA_HUY`) |
| **`domain.inventory`** | `Kho`, `ViTriKho`, `DinhMucTonKho`, `TonKho`, `TheKho`, `PhieuKho` *(abstract)*, `PhieuNhapKho`, `MucNhapKho`, `PhieuXuatKho`, `MucXuatKho`, `BienBanBanGiao`, `PhienKiemKe`, `BanKiemKe`, `MucKiemKe`, `PhieuCanBangKho`, `CanhBaoTonKho`, `BaoCaoXNT` | `KhoDAM`, `TonKhoDAM`, `TheKhoDAM`, `PhieuNhapKhoDAM`, `PhieuXuatKhoDAM`, `PhienKiemKeDAM` | `kho`, `vi_tri_kho`, `ton_kho` *(gộp định mức)*, `the_kho`, `phieu_nhap_kho`, `muc_nhap_kho`, `phieu_xuat_kho` *(gộp BBBG)*, `muc_xuat_kho`, `phien_kiem_ke` *(gộp Ban KK)*, `muc_kiem_ke` *(10 bảng)* + 02 Views (`v_canh_bao_ton_kho`, `v_bao_cao_xnt`) | `UC05`, `UC06`, `UC07` | Create, Read, Update *(ACID row-level lock trên `ton_kho`; append-only trên `the_kho`)* |

> **Tổng cộng**: `8 + 2 + 3 + 10 = 23 bảng` chuẩn 3NF + `02 SQL Views` (`v_canh_bao_ton_kho`, `v_bao_cao_xnt`) trong schema `warehouse_db` (PostgreSQL 16), ánh xạ đầy đủ từ **27 lớp lĩnh vực** (6 subpackages `quantri`, `danhmuc`, `capphat`, `vanhanhkho`, `kiemkebaocao`, `common`) và **08 Enum**.

---

## 4. Sơ đồ Gói Rendered (5 Tầng Xếp chồng Chuẩn UML 2.5)

![Sơ đồ Gói và Kiến trúc Phân tầng](../diagrams/package-diagram.png)

### File nguồn PlantUML & Lệnh Render
- Mã nguồn PlantUML: [package-diagram.puml](../plantuml/package-diagram.puml)
- Render bằng script: [render-diagrams.bat](../scripts/render-diagrams.bat) (cấu hình `%PLANTUML_JAR%`).

---

## 5. Đề xuất Phương án Phân mảnh Mô hình Lĩnh vực & Sơ đồ Gói Miền (`com.warehouse.domain.*`)

### 5.1 Cơ sở Phương pháp luận (IT3120 — Mô-đun hóa Hệ thống)
Theo giáo trình **`20222-KienTrucHeThong.pdf` (Slide 5 — Mô-đun hóa hệ thống)** và **`Tk1-KienTrucTongQuan.pdf` (Slide 4)**, việc phân mảnh mô hình lĩnh vực (gồm **27 lớp thực thể** + **08 Enum**, ánh xạ sang **23 bảng 3NF + 02 Views** trong `database/schema.sql`) vào các gói con phải dựa trên các tiêu chí kỹ thuật sau:
1. **Độ gắn kết cao (High Cohesion / Common Closure Principle)**: Các lớp có mật độ liên kết cấu trúc dày đặc trên Biểu đồ lớp (`domain-class-diagram.puml`), trao đổi nhiều thông điệp trên Sơ đồ giao tiếp (`communication-diagrams.puml`) và cùng biến đổi trong một ranh giới giao dịch CRUDE/ACID phải nằm trong cùng một gói.
2. **Liên kết lỏng (Loose Coupling)**: Giảm thiểu số lượng phụ thuộc xuyên gói; chỉ để lộ các phần tử thực sự cần thiết qua `«import»` và ẩn phụ thuộc nội bộ qua `«access»`.
3. **Không phụ thuộc vòng (Acyclic Dependencies Principle — DAG)**: Đồ thị phụ thuộc giữa các gói con bắt buộc là đồ thị có hướng không chu trình (DAG), bảo đảm khả năng biên dịch, kiểm thử độc lập và phân công song song cho nhóm 7 thành viên.

### 5.2 So sánh và Lựa chọn Chiến lược Phân mảnh

| Tiêu chí Đánh giá | Phương án A: Phân mảnh theo Ca sử dụng (`UC01`–`UC07`) | Phương án B: Phân mảnh theo Tầng kỹ thuật thuần túy (1 gói đơn khối) | Phương án C (ĐƯỢC CHỌN): Phân mảnh theo Miền con Nghiệp vụ gắn kết cao (04 gói) |
|:--|:--|:--|:--|
| **Cấu trúc gói đề xuất** | 7 gói tương ứng `uc01`..`uc07` | 1 gói `com.warehouse.domain` chứa toàn bộ 27 lớp + 8 enum (hoặc tách `entity`/`enum`) | **4 gói miền con** (và tương ứng 6 subpackages khi tách vận hành/kiểm kê trong code `pd/`): `domain.material`, `domain.identity`, `domain.allocation`, `domain.inventory` |
| **Mức độ gắn kết (Cohesion)** | Trung bình — `UC03` và `UC04` cùng sở hữu `YeuCauCapPhat`; `UC05`, `UC06`, `UC07` cùng thao tác `TonKho` & `TheKho`. | **Rất thấp (God Package)** — trộn lẫn bảo mật RBAC, danh mục tĩnh, cấp phát và vận hành kho vào một không gian tên. | **Rất cao** — mỗi gói đại diện cho một ngữ cảnh nghiệp vụ (Bounded Context) thống nhất, khớp trực tiếp với các nhóm bảng trong `database/schema.sql`. |
| **Phụ thuộc vòng (DAG)** | **Vi phạm nghiêm trọng** — nhiều UC dùng chung chéo thực thể gây chu trình `UC05 <-> UC06 <-> UC07`. | Không có (vì chỉ có 1 gói), nhưng không cô lập được thay đổi. | **Đảm bảo DAG 100%** — phân tầng phụ thuộc rõ ràng 3 bậc: `{material, identity} <- allocation <- inventory`. |
| **Khả năng bảo trì & mở rộng** | Khó — sửa `TonKho` hoặc `VatTu` làm vỡ ranh giới nhiều gói UC. | Khó — file/gói phình to, dễ phát sinh phụ thuộc ngầm giữa các lớp không liên quan. | **Tối ưu** — khớp trực tiếp với kiến trúc 5 tầng (`package-diagram.puml`) và nhóm DAM tương ứng. |

#### Đánh giá Chuyên sâu: Giữ 04 Gói hay Tách 05 Gói (`stock` vs `warehouse_ops`) & Tái cấu trúc `PhongBan`
1. **Lý do KHÔNG tách `domain.inventory` thành `domain.stock` và `domain.warehouse_ops` (giữ 04 gói chuẩn)**:
   - Nếu tách `stock` (`Kho`, `ViTriKho`, `TonKho`, `TheKho`) và `warehouse_ops` (`PhieuKho`, `PhieuNhapKho`, `MucNhapKho`, `PhieuXuatKho`, `MucXuatKho`, `PhienKiemKe`, `MucKiemKe`):
     - Theo `database/schema.sql`, `the_kho` lưu `ma_chung_tu` đối soát từ `phieu_nhap_kho` và `phieu_xuat_kho`, đồng thời cập nhật tồn theo nghiệp vụ vận hành kho.
     - Ngược lại, `PhieuNhapKho`, `PhieuXuatKho`, `MucNhapKho` (`ma_vi_tri`), `PhienKiemKe` đều tham chiếu trực tiếp `Kho`, `ViTriKho` và cập nhật `TonKho`, nghĩa là `warehouse_ops` phụ thuộc vào `stock`.
     - Kết quả sẽ tạo ra **chu trình phụ thuộc hai chiều (`stock <-> warehouse_ops`)**, vi phạm nguyên lý DAG và xé lẻ ranh giới giao dịch ACID của `UC05`–`UC07`. Do đó, gộp chung trên sơ đồ gói là **`com.warehouse.domain.inventory`** (hoặc tách rạch ròi theo bậc DAG `danhmuc` $\leftarrow$ `vanhanhkho` $\leftarrow$ `kiemkebaocao` ở tầng code `pd/`).
2. **Quyết định Tái cấu trúc tránh Phụ thuộc vòng (ADP) cho `PhongBan`**:
   - Trong sơ đồ phân tích ban đầu (`domain-class-diagram.puml`), `PhongBan` nằm gần `YeuCauCapPhat`. Tuy nhiên, theo `database/schema.sql` (Nhóm 2: Tổ chức, Nhân sự & Bảo mật RBAC), `nhan_vien` giữ khóa ngoại `ma_phong_ban -> phong_ban(ma_phong_ban)`. Nếu đặt `PhongBan` ở `domain.allocation` và `NhanVien` ở `domain.identity`, ta sẽ bị phụ thuộc vòng `identity` (`NhanVien -> PhongBan`) $\leftrightarrow$ `allocation` (`YeuCauCapPhat -> NhanVien`).
   - Do đó, phương án phân mảnh **đặt `PhongBan` vào `com.warehouse.domain.identity`** *(Tổ chức, Nhân sự & Phân quyền RBAC)*, đưa `domain.identity` trở thành gói lõi độc lập (0 phụ thuộc ra ngoài), loại bỏ hoàn toàn chu trình với `domain.allocation`.

### 5.3 Chi tiết Phân bổ Các Lớp Lĩnh vực, 08 Enum & 23 Bảng + 02 Views vào 04 Gói Miền

| Bậc DAG | Gói miền (`com.warehouse.domain.*`) | Lớp thực thể miền | Enum (08 enum) | Bảng PostgreSQL 16 (`database/schema.sql` — 23 bảng + 02 Views) | Phụ thuộc ra ngoài (`«import»` / `«access»`) |
|:---:|:--|:--|:--|:--|:--|
| **Bậc 0** *(Lõi độc lập)* | **`domain.material`** *(Danh mục & Hồ sơ Vật tư)* | `DanhMuc`, `VatTu` *(2 lớp)* | `TrangThaiVT` *(1)* | `danh_muc`, `vat_tu` *(2 bảng)* | **Không phụ thuộc** gói nào ($\emptyset$). |
| **Bậc 0** *(Lõi độc lập)* | **`domain.identity`** *(Tổ chức, Nhân sự & RBAC)* | `PhongBan`, `NhanVien`, `TaiKhoan`, `VaiTro`, `Quyen`, `NhatKyKiemToan` *(6 lớp)* | `TrangThaiTaiKhoan` *(1)* | `phong_ban`, `nhan_vien`, `tai_khoan`, `vai_tro`, `tai_khoan_vai_tro`, `quyen`, `vai_tro_quyen`, `nhat_ky_kiem_toan` *(8 bảng)* | **Không phụ thuộc** gói nào ($\emptyset$). |
| **Bậc 1** *(Cấp phát nội bộ)* | **`domain.allocation`** *(Yêu cầu & Phê duyệt Cấp phát)* | `YeuCauCapPhat`, `ChiTietYeuCau`, `LichSuPheDuyet` *(3 lớp)* | `TrangThaiYeuCau`, `LoaiQuyetDinh` *(2)* | `yeu_cau_cap_phat`, `chi_tiet_yeu_cau`, `lich_su_phe_duyet` *(3 bảng)* | - `..> domain.identity : «import»` (`PhongBan`, `NhanVien`)<br>- `..> domain.material : «import»` (`VatTu`) |
| **Bậc 2** *(Vận hành kho)* | **`domain.inventory`** *(Kho bãi, Tồn kho, Nhập/Xuất & Kiểm kê)* | `Kho`, `ViTriKho`, `DinhMucTonKho`, `TonKho`, `CanhBaoTonKho`, `TheKho`, `PhieuKho` *(abstract)*, `PhieuNhapKho`, `MucNhapKho`, `PhieuXuatKho`, `MucXuatKho`, `BienBanBanGiao`, `PhienKiemKe`, `BanKiemKe`, `MucKiemKe`, `PhieuCanBangKho`, `BaoCaoXNT` | `LyDoNhap`, `LyDoXuat`, `TrangThaiKiemKe`, `LoaiChenhLech` *(4)* | `kho`, `vi_tri_kho`, `ton_kho`, `the_kho`, `phieu_nhap_kho`, `muc_nhap_kho`, `phieu_xuat_kho`, `muc_xuat_kho`, `phien_kiem_ke`, `muc_kiem_ke` *(10 bảng)* + `v_canh_bao_ton_kho`, `v_bao_cao_xnt` *(2 Views)* | - `..> domain.material : «import»` (`VatTu`)<br>- `..> domain.identity : «access»` (`NhanVien`, `PhongBan`)<br>- `..> domain.allocation : «access»` (`YeuCauCapPhat` làm căn cứ xuất kho) |

#### Giải thích Ngữ nghĩa `«import»` vs `«access»` trong Nội bộ Tầng Miền
- **`«import»` (Nhập công khai)**: Áp dụng cho các liên kết cấu trúc cốt lõi mà lớp ở gói đích xuất hiện công khai trong giao diện dữ liệu của gói nguồn (`allocation` công khai mang thông tin `PhongBan`, `NhanVien`, `VatTu` trên hồ sơ yêu cầu cấp phát; `inventory` công khai gắn mọi giao dịch tồn/nhập/xuất/kiểm kê với `VatTu`).
- **`«access»` (Truy cập riêng tư)**: Áp dụng cho `inventory ..> identity` và `inventory ..> allocation` nhằm giữ các thông tin xác thực/RBAC (`TaiKhoan`, `VaiTro`, `Quyen`) và luồng phê duyệt cấp phát (`YeuCauCapPhat`) ở chế độ đóng gói riêng tư bên trong `inventory`, tránh rò rỉ phụ thuộc bắc cầu ra các thành phần chỉ tương tác với gói kho vận (tuân thủ Slide 45 `20222-KienTrucHeThong.pdf`).

### 5.4 Sơ đồ Gói Phân mảnh Mô hình Lĩnh vực Rendered (UML 2.5)

![Sơ đồ Gói Phân mảnh Mô hình Lĩnh vực](../diagrams/domain-package-diagram.png)

- **Mã nguồn PlantUML**: [domain-package-diagram.puml](../plantuml/domain-package-diagram.puml)
- **Render bằng script**: [render-diagrams.bat](../scripts/render-diagrams.bat) (cấu hình `%PLANTUML_JAR%`).
