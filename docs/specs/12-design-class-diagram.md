# 12 - Biểu đồ Lớp Thiết kế Chi tiết (Design Class Diagram)

## 1. Tổng quan và Chuẩn hóa Kiến trúc Phân tầng (5 Tầng)

Theo giáo trình **IT3120 - Ch05 Thiết kế Lớp (`20222-Ch05-ThietKeLop.pdf`) & Ch06 Mẫu Thiết kế (`20242-Ch06-MauThietKe.pdf`)**:
Biểu đồ lớp thiết kế (Design Class Diagram - DCD) chuyển tiếp từ Biểu đồ lớp lĩnh vực (`05-domain-class-diagram.md`) sang mô hình thiết kế phần mềm hướng đối tượng đầy đủ cho toàn bộ **07 Ca sử dụng cốt lõi (`UC01`–`UC07`)**, sẵn sàng sinh mã nguồn Java 17 / Spring Boot 3.

### Liên kết với Kiến trúc Gói 5 Tầng (`HCI` – `PD` – `DM` – `PA` – `Foundation`):
Biểu đồ lớp thiết kế chi tiết ánh xạ trực tiếp vào **kiến trúc 5 tầng** của [10-package-diagram.md](./10-package-diagram.md) *(trong khi các đường sống trên Sơ đồ Tuần tự thể hiện **4 tầng thực thi runtime** xuyên qua 5 tầng gói này)*:
- **Tầng Giao diện & Điều khiển (`HCI` — `Controllers`)**: `AuthController` (UC01), `VatTuController` (UC02), `YeuCauCapPhatController` (UC03, UC04), `NhapKhoController` (UC05), `XuatKhoController` (UC06), `KiemKeController` (UC07). Mọi Controller **chỉ phụ thuộc vào Interface tầng Service (`PD`)** (đã sửa lỗi `YeuCauCapPhatController --> YeuCauCapPhatDAO` thành `YeuCauCapPhatController --> YeuCauCapPhatService` và bổ sung đầy đủ `KiemKeController --> KiemKeService`).
- **Tầng Miền Nghiệp vụ (`PD` — `Services` & `Entities`)**:
  - `Services`: Gồm cặp Interface/Implementation cho cả 7 UC (`AuthService`/`AuthServiceImpl`, `VatTuService`/`VatTuServiceImpl`, `YeuCauCapPhatService`/`YeuCauCapPhatServiceImpl`, `NhapKhoService`/`NhapKhoServiceImpl`, `XuatKhoService`/`XuatKhoServiceImpl`, `KiemKeService`/`KiemKeServiceImpl`, `TonKhoService`/`TonKhoServiceImpl`).
  - `Entities`: Đóng gói dữ liệu và quy tắc bất biến (`PhieuKho`, `PhieuNhapKho`, `MucNhap`, `PhieuXuatKho`, `MucXuat`, `VatTu`, `TonKho`, `YeuCauCapPhat`, `PhienKiemKe`, `TheKho`, `TaiKhoan`).
- **Tầng Hạ tầng Vật lý (`PA` — `EmailService`, Security/Audit integration)**: Hỗ trợ thông báo SMTP TLS 587 (`LowStockAlertObserver` $\rightarrow$ `EmailService`) và hạ tầng bảo mật JWT/RBAC.
- **Tầng Quản lý Dữ liệu (`DM` — `DAO / DAM`)**: Phân tách giao diện theo ISP (`GenericDAO<T, ID>`, `AuthDAO`, `VatTuDAO`, `YeuCauCapPhatDAO`, `PhieuNhapDAO`, `PhieuXuatDAO`, `TonKhoDAO`, `KiemKeDAO`, `TheKhoDAO`), được hiện thực bởi các lớp `*DAM` tương ứng trên CSDL **23 bảng 3NF + 02 SQL Views + 10 Indexes** PostgreSQL 16.
- **Tầng Nền tảng Dùng chung (`Foundation`)**: Cung cấp các ngoại lệ nghiệp vụ (`BusinessException`, `InsufficientStockException`, `InventoryLockedException`) và lớp tiện ích cho `HCI`, `PD` và `DM`.

### Bảng Ánh xạ Tương đương DAM ↔ DAO (CSDL 23 Bảng 3NF + 02 SQL Views)
Các giao diện `*DAO` trên DCD tương ứng 1-1 với các lớp hiện thực `*DAM` trong [10-package-diagram.md](./10-package-diagram.md) và [14-dam-classes.md](./14-dam-classes.md):

| Giao diện DAO trên DCD | Lớp hiện thực DAM (`com.warehouse.dam`) | Bảng / View PostgreSQL 16 tương ứng (`warehouse_db`) |
|:--|:--|:--|
| `GenericDAO<T, ID>` | `AbstractDAM<T, ID>` | *(Lớp cơ sở JDBC/Connection Pool)* |
| `AuthDAO` | `TaiKhoanDAM` *(+ `NhatKyKiemToanDAM` cho Audit Log)* | `tai_khoan`, `nhan_vien`, `vai_tro`, `tai_khoan_vai_tro`, `quyen`, `vai_tro_quyen`, `nhat_ky_kiem_toan` |
| `VatTuDAO` | `VatTuDAM` *(+ `DanhMucDAM` cho cây `danh_muc`)* | `vat_tu`, `danh_muc` |
| `YeuCauCapPhatDAO` | `YeuCauCapPhatDAM` *(+ `PhongBanDAM`, `LichSuPheDuyetDAM`)* | `yeu_cau_cap_phat`, `chi_tiet_yeu_cau`, `lich_su_phe_duyet`, `phong_ban` |
| `TonKhoDAO` | `TonKhoDAM` | `ton_kho` *(gộp định mức Min/Max)* + SQL View `v_canh_bao_ton_kho` |
| `PhieuNhapDAO` | `PhieuNhapKhoDAM` *(+ `KhoDAM` cho kho & vị trí 4 cấp)* | `phieu_nhap_kho`, `muc_nhap_kho`, `kho`, `vi_tri_kho` |
| `PhieuXuatDAO` | `PhieuXuatKhoDAM` | `phieu_xuat_kho` *(gộp BBBG: `ma_bbbg`, `xac_nhan_hai_ben`)*, `muc_xuat_kho` |
| `TheKhoDAO` | `TheKhoDAM` *(Bổ sung)* | `the_kho` + SQL View `v_bao_cao_xnt` |
| `KiemKeDAO` | `PhienKiemKeDAM` | `phien_kiem_ke` *(gộp ban kiểm kê)*, `muc_kiem_ke` |

> **Các lớp DAM bổ sung (`DanhMucDAM`, `TheKhoDAM`, `NhatKyKiemToanDAM`, `LichSuPheDuyetDAM`)** được đặc tả chi tiết trong [14-dam-classes.md](./14-dam-classes.md) nhằm đảm bảo bao phủ trọn vẹn **23 bảng chuẩn 3NF + 02 SQL Views**.

---

## 2. Áp dụng Nguyên lý SOLID & Mẫu Thiết kế GoF

1. **Nguyên lý SOLID (Slides 55–73 `20222-Ch05-ThietKeLop.pdf`)**:
   - **S (Single Responsibility)**: Tách biệt rõ `Controller` (tiếp nhận REST DTO), `ServiceImpl` (điều phối nghiệp vụ & transaction), `Entity` (trạng thái & bất biến miền), `DAO/DAM` (SQL JDBC/PostgreSQL).
   - **O (Open/Closed)**: Dễ dàng bổ sung Observer mới gắn vào `TonKhoSubject` hoặc loại phiếu kho mới qua `PhieuKhoFactory` mà không sửa mã lõi `TonKhoServiceImpl`.
   - **L (Liskov Substitution)**: `PhieuNhapKho` và `PhieuXuatKho` kế thừa hợp lệ `PhieuKho` theo quan hệ *"a-kind-of"*, bảo toàn hành vi chung về mã phiếu, kho, nhân viên lập và ngày lập.
   - **I (Interface Segregation)**: Chia nhỏ 8 interface DAO chuyên biệt thay vì một DAO khổng lồ, không ép Service phụ thuộc các phương thức không dùng tới.
   - **D (Dependency Inversion)**: Tầng cao (`Controller`, `ServiceImpl`) chỉ phụ thuộc vào trừu tượng (`Service`, `DAO`, `PhieuKhoFactory`, `TonKhoObserver`, `EmailService`) thông qua Constructor Injection.
2. **Các mẫu thiết kế GoF áp dụng**:
   - **Factory Method (`PhieuKhoFactory` / `ConcretePhieuKhoFactory`)**: Đóng gói việc khởi tạo `PhieuNhapKho` và `PhieuXuatKho` cùng danh sách mục chi tiết.
   - **Observer Pattern (`TonKhoSubject`, `TonKhoObserver`, `LowStockAlertObserver`, `AuditLogObserver`)**: Tự động phát cảnh báo tồn kho thấp qua Dashboard/Email và ghi vết Audit Log khi biến động tồn chạm ngưỡng an toàn.

*(Xem đánh giá chi tiết các chỉ số Coupling, Quy tắc Demeter, Cohesion, 5 loại Connascence và SOLID tại [21-message-contracts-and-methods.md](./21-message-contracts-and-methods.md).)*

---

## 3. Tham chiếu Đầy đủ 14 Hợp đồng Thông điệp & 07 Đặc tả Phương thức

Toàn bộ **14 Hợp đồng Thông điệp (`HD-01` đến `HD-14`, 2 hợp đồng/UC)** theo mẫu chuẩn `thoa-thuan-thong-diep.odt`, **07 Đặc tả Phương thức (`M-01` đến `M-07`)** theo mẫu `dac-ta-phuong-thuc.odt` và **06 Bất biến OCL** được trình bày chi tiết tại:
- **[21 - Hợp đồng Thông điệp, Đặc tả Phương thức, OCL & Chất lượng Thiết kế](./21-message-contracts-and-methods.md)**

| Ca sử dụng | Lớp Dịch vụ Cốt lõi | Mã Hợp đồng Thông điệp | Mã Đặc tả Phương thức |
|:---:|:---|:---|:---|
| **UC01** | `AuthServiceImpl` | `HD-01` (`taoTaiKhoanVaNhanVien`), `HD-02` (`capNhatPhanQuyenRBAC`) | `M-01` *(Vũ Hòa Bình)* |
| **UC02** | `VatTuServiceImpl` | `HD-03` (`luuDanhMucVatTu`), `HD-04` (`taoHoacCapNhatVatTu`) | `M-02` *(Nguyễn Trung Ngân)* |
| **UC03** | `YeuCauCapPhatServiceImpl` | `HD-05` (`lapYeuCauCapPhat`), `HD-06` (`huyYeuCauCapPhat`) | `M-03` *(Lý Công Hiếu)* |
| **UC04** | `YeuCauCapPhatServiceImpl` | `HD-07` (`pheDuyetYeuCau`), `HD-08` (`tuChoiYeuCau`) | `M-04` *(Phạm Duy Hiếu)* |
| **UC05** | `NhapKhoServiceImpl`, `TonKhoServiceImpl` | `HD-09` (`taoPhieuNhapKho`), `HD-10` (`congTonKho`) | `M-05` *(Hoàng Trọng Đức Anh)* |
| **UC06** | `XuatKhoServiceImpl`, `TonKhoServiceImpl` | `HD-11` (`taoPhieuXuatKho`), `HD-12` (`truTonKho`) | `M-06` *(Đỗ Duy Đức)* |
| **UC07** | `KiemKeServiceImpl` | `HD-13` (`khoiTaoPhienKiemKe`), `HD-14` (`pheDuyetVaCanBangKho`) | `M-07` *(Hồ Hà An Nam)* |

---

## 4. Biểu đồ Lớp Thiết kế Chi tiết Rendered

![Biểu đồ Lớp Thiết kế](../diagrams/design-class-diagram.png)

## 5. File nguồn PlantUML
Sơ đồ PlantUML hoàn chỉnh: [design-class-diagram.puml](../plantuml/design-class-diagram.puml).  
Render đồ họa bằng script [render-diagrams.bat](../scripts/render-diagrams.bat) (cấu hình `%PLANTUML_JAR%`).
