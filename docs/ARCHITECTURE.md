# Tài liệu Kiến trúc Tổng thể — G8 Internal WMS

> **Học phần:** IT3120 — Phân tích và Thiết kế Hệ thống Thông tin (HUST — SoICT)  
> **Phạm vi nghiệp vụ:** Hệ thống Quản lý Vật tư & Kho hàng **Nội bộ Tổ chức** (KHÔNG có PO/SO thương mại, 3PL, OMS, RMA, hay giá bán).  
> **Nguồn chân lý (Single Source of Truth):** [Báo cáo 7-Chain-Quản lý kho.docx](../report/7-Chain-Qu%E1%BA%A3n%20l%C3%BD%20kho.docx) · [DDL PostgreSQL 16](../database/schema.sql)

---

## 1. Quy ước Cốt lõi, 07 Ca sử dụng & 04 Vai trò RBAC

### 1.1 Phân công 07 Ca sử dụng Cốt lõi (1 Thành viên = 1 UC Owner)

| Mã UC | Tên Ca sử dụng Cốt lõi | Owner (Mã NV) | Số GD | UUCW | Tài liệu đặc tả |
|:---:|:---|:---|:---:|:---:|:---|
| **UC01** | Quản trị Người dùng & Phân quyền RBAC | Vũ Hòa Bình (`NV001`, TV1 — PM & Lead Architect) | 7 | 10 | [03-use-case-specs.md](specs/03-use-case-specs.md) |
| **UC02** | Quản lý Danh mục & Hồ sơ Vật tư, Thiết bị | Nguyễn Trung Ngân (`NV004`, TV4 — Database Architect) | 9 | 15 | [13-database-design.md](specs/13-database-design.md) |
| **UC03** | Lập & Theo dõi Yêu cầu Cấp phát Vật tư | Lý Công Hiếu (`NV002`, TV2 — BA 1) | 9 | 15 | [20-real-use-cases.md](specs/20-real-use-cases.md) |
| **UC04** | Thẩm định & Phê duyệt Yêu cầu Cấp phát | Phạm Duy Hiếu (`NV003`, TV3 — BA 2) | 7 | 10 | [20-real-use-cases.md](specs/20-real-use-cases.md) |
| **UC05** | Quản lý Nhập kho & Điều chuyển Vật tư | Hoàng Trọng Đức Anh (`NV005`, TV5 — System Architect) | 10 | 15 | [12-design-class-diagram.md](specs/12-design-class-diagram.md) |
| **UC06** | Quản lý Xuất kho & Bàn giao Cấp phát | Đỗ Duy Đức (`NV006`, TV6 — UI/UX Designer) | 10 | 15 | [15-ui-design.md](specs/15-ui-design.md) |
| **UC07** | Kiểm kê Kho hàng & Báo cáo Thống kê | Hồ Hà An Nam (`NV007`, TV7 — QA Lead & Auditor) | 9 | 15 | [17-functional-model.md](specs/17-functional-model.md) |

> **Quy mô UCP (Karner, 1993 & McConnell, 1996):** `UAW = 13`, `UUCW = 95` (61 giao dịch), `UUCP = 108`, `TCF = 1.015`, `EF = 0.755` $\rightarrow$ **`UCP = 82.76`**, Effort = **1,655 giờ** (~15 tuần học kỳ / ~5.57 tháng McConnell). Chi tiết tại [16-ucp-estimation.md](specs/16-ucp-estimation.md).

### 1.2 04 Vai trò RBAC & Quy ước Mã chứng từ

- **4 Vai trò RBAC:**
  - `ROLE_ADMIN`: Quản trị nhân sự, phòng ban, tài khoản, phân quyền RBAC và nhật ký kiểm toán (`UC01`).
  - `ROLE_WAREHOUSE_MGR`: Quản trị danh mục & vật tư (`UC02`), thẩm định/duyệt yêu cầu (`UC04`), mở/duyệt kiểm kê & báo cáo XNT (`UC07`).
  - `ROLE_DEPT_STAFF`: Lập, theo dõi và hủy yêu cầu cấp phát thuộc phòng ban (`UC03`), ký nhận bàn giao (`UC06`).
  - `ROLE_WAREHOUSE_STAFF`: Thực hiện nhập kho/điều chuyển (`UC05`), xuất kho & bàn giao (`UC06`), kiểm đếm thực tế (`UC07`).
- **Quy ước Định danh & Chứng từ:**
  - Thực thể & bảng vật tư duy nhất: `VatTu` / `vat_tu` / `ma_vt` / `ten_vt`.
  - Mã chứng từ: `YC-YYYYMMDD-XXX` (Yêu cầu), `PNK-YYYYMMDD-XXX` (Phiếu nhập), `PXK-YYYYMMDD-XXX` (Phiếu xuất), `BBBG-YYYYMMDD-XXX` (Biên bản bàn giao), `PKK-YYYYMMDD-XXX` (Kiểm kê), `PCB-YYYYMMDD-XXX` (Cân bằng), `LOG-YYYYMMDD-XXX` (Audit Log).

---

## 2. Kiến trúc Phần mềm 5 Tầng, Mẫu GoF & 16 Thẻ CRC

Hệ thống tuân thủ kiến trúc phân tầng **5 tầng chuẩn OOSAD** (phụ thuộc một chiều từ trên xuống, không chu trình — xem [10-package-diagram.md](specs/10-package-diagram.md), [22-component-diagram.md](specs/22-component-diagram.md), và [backend/README.md](../backend/README.md)):

1. **HCI (Human-Computer Interaction):** Web SPA (`HTML5/CSS3/ES6 + Chart.js`), PDA Barcode Client, và các REST Controllers (`AuthController`, `VatTuController`, `YeuCauCapPhatController`, `NhapKhoController`, `XuatKhoController`, `KiemKeController`).
2. **PD (Problem Domain — 6 subpackages, 27 lớp miền, 8 Enums):**
   - `pd.quantri`: `PhongBan`, `NhanVien`, `TaiKhoan`, `VaiTro`, `Quyen`, `NhatKyKiemToan`
   - `pd.danhmuc`: `DanhMuc`, `VatTu`, `Kho`, `ViTriKho`, `DinhMucTonKho`, `TonKho`
   - `pd.capphat`: `YeuCauCapPhat`, `ChiTietYeuCau`, `LichSuPheDuyet`
   - `pd.vanhanhkho`: `PhieuNhapKho`, `MucNhapKho`, `PhieuXuatKho`, `MucXuatKho`, `BienBanBanGiao`, `TheKho`, `CanhBaoTonKho`
   - `pd.kiemkebaocao`: `PhienKiemKe`, `BanKiemKe`, `MucKiemKe`, `PhieuCanBangKho`, `BaoCaoXNT`
   - `pd.common`: lớp cơ sở `PhieuKho`, `PhieuKhoFactory`, `TonKhoSubject`, `TonKhoObserver`, Service Interfaces/Impls.
   - **08 Enums:** `TrangThaiTaiKhoan`, `TrangThaiVT`, `TrangThaiYeuCau`, `LoaiQuyetDinh`, `LyDoNhap`, `LyDoXuat`, `TrangThaiKiemKe`, `LoaiChenhLech`.
3. **DM (Data Management):** Lớp cơ sở `AbstractDAM<T, ID>` (JDBC `DataSource`, Java `Stream<T>`) và các lớp `*DAM` cụ thể ([14-dam-classes.md](specs/14-dam-classes.md)).
4. **PA (Physical Architecture):** Spring Security (JWT `HS256`, `BCryptPasswordEncoder`), HikariCP + PostgreSQL 16 ACID, SMTP Relay (`TLS :587`).
5. **Foundation:** Ngoại lệ nghiệp vụ (`BusinessException`, `InsufficientStockException`, `InventoryLockedException`) và tiện ích sinh mã (`IdGenerator`), Barcode/QR.

### 2.1 Mẫu Thiết kế GoF & Tóm tắt 16 Thẻ CRC
- **Factory Method (`PhieuKhoFactory`):** Khởi tạo thống nhất `PhieuNhapKho`, `PhieuXuatKho` và chứng từ cân bằng kiểm kê `PCB-*`.
- **Observer (`TonKhoSubject` $\rightarrow$ `LowStockAlertObserver`, `AuditLogObserver`):** Tự động cảnh báo khi `so_luong_thuc_te <= nguong_toi_thieu` và ghi `nhat_ky_kiem_toan` trong giao dịch ACID.
- **16 Thẻ CRC trọng tâm** ([19-transition-to-design-and-crc.md](specs/19-transition-to-design-and-crc.md)):
  - *Tổ chức & RBAC:* `TaiKhoan` (`CRC-01`), `VaiTro / Quyen` (`CRC-02`), `PhongBan` (`CRC-03`).
  - *Danh mục & Tồn kho:* `DanhMuc` (`CRC-04`), `VatTu` (`CRC-05`), `TonKho` (`CRC-06`).
  - *Cấp phát:* `YeuCauCapPhat` (`CRC-07`), `ChiTietYeuCau` (`CRC-08`), `LichSuPheDuyet` (`CRC-09`).
  - *Kho vận & Kiểm kê:* `PhieuNhapKho` (`CRC-10`), `PhieuXuatKho` (`CRC-11`), `TheKho` (`CRC-12`), `PhienKiemKe` (`CRC-13`), `MucKiemKe` (`CRC-14`).
  - *Điều phối Dịch vụ:* `TonKhoService` (`CRC-15`), `YeuCauCapPhatService` (`CRC-16`).

---

## 3. Bản đồ Cơ sở Dữ liệu PostgreSQL 16 (23 Bảng 3NF + 02 Views + 10 Indexes)

Chi tiết triển khai tại [database/schema.sql](../database/schema.sql), [database/seed-data.sql](../database/seed-data.sql), [database/README.md](../database/README.md) và [13-database-design.md](specs/13-database-design.md):

- **Nhóm Quản trị & Kiểm toán (8 bảng):** `phong_ban` (dùng `han_muc_ky`), `nhan_vien`, `tai_khoan` (`so_lan_sai`, `bat_buoc_doi_mk`, trạng thái `HOAT_DONG`/`BI_KHOA`/`NGUNG_HOAT_DONG`), `vai_tro`, `quyen`, `tai_khoan_vai_tro`, `vai_tro_quyen`, `nhat_ky_kiem_toan` (`ma_log`, `dia_chi_ip`).
- **Nhóm Danh mục, Kho & Tồn kho (6 bảng):** `danh_muc`, `vat_tu` (`ma_vt`, `ten_vt`), `kho`, `vi_tri_kho` (4 cấp `day_ke, ke, tang, o_ke`), `ton_kho` (gộp định mức `so_luong_thuc_te`, `so_luong_da_giu_cho`, `nguong_toi_thieu`, `nguong_toi_da`, `dang_khoa_kiem_ke`), `the_kho` (sổ cái append-only).
- **Nhóm Yêu cầu & Phê duyệt (3 bảng):** `yeu_cau_cap_phat`, `chi_tiet_yeu_cau`, `lich_su_phe_duyet`.
- **Nhóm Nhập/Xuất & Kiểm kê (6 bảng):** `phieu_nhap_kho`, `muc_nhap_kho`, `phieu_xuat_kho` (gộp BBBG: `ma_bbbg`, `thoi_gian_ky_nhan`, `xac_nhan_hai_ben`), `muc_xuat_kho`, `phien_kiem_ke` (gộp ban kiểm kê: `truong_ban_kk`, `thanh_vien_ban_kk`), `muc_kiem_ke` (`chenh_lech INT GENERATED ALWAYS AS (so_luong_thuc_te - so_luong_so_sach) STORED`).
- **02 SQL Views (thay thế bảng suy diễn dư thừa):**
  - `v_canh_bao_ton_kho`: Lọc các cặp `(ma_kho, ma_vt)` có `so_luong_thuc_te <= nguong_toi_thieu`.
  - `v_bao_cao_xnt`: Tổng hợp từ `the_kho` theo kỳ (`tong_ton_cuoi = tong_ton_dau + tong_nhap - tong_xuat`).
- **10 Indexes tối ưu:** `idx_vat_tu_danh_muc`, `idx_vat_tu_trang_thai`, `idx_ton_kho_thuc_te`, `idx_yeu_cau_trang_thai`, `idx_yeu_cau_phong_ban`, `idx_the_kho_thoi_diem`, `idx_pnk_ngay_nhap`, `idx_pxk_ngay_xuat`, `idx_audit_log_thoi_diem`, và **Unique Partial Index `idx_pkk_kho_trang_thai`** (bảo đảm `BR26`: tối đa 1 phiên kiểm kê đang mở trên mỗi kho).

---

## 4. Nhóm REST API, Bảo mật & Quy tắc Nghiệp vụ Trọng yếu

### 4.1 Các Nhóm Endpoint REST API Cốt lõi (`/api/v1/**`)

| Phân hệ / UC | Controller | Nhóm Endpoint | Phương thức chính | Quyền RBAC yêu cầu (`BR02`) |
|:--|:--|:--|:--|:--|
| **Xác thực nền tảng** | `AuthController` | `/api/v1/auth/**` | `POST /login`, `GET /me`, `POST /change-password` | Public (`login`), Authenticated (`me`, `change-password`) |
| **UC01 — Quản trị** | `QuanTriController` | `/api/v1/admin/**` | `departments`, `employees`, `users`, `PUT /users/{u}/roles`, `GET /roles`, `GET /permissions`, `PUT /roles/{id}/permissions`, `GET /audit-logs` | `ROLE_ADMIN` |
| **UC02 — Danh mục & VT** | `DanhMucVatTuController` | `/api/v1/catalog/**` | `GET /departments`, `categories`, `items`, `PATCH /items/{maVt}/status`, `warehouses`, `locations`, `stocks`, `PUT /stocks/thresholds` | `ROLE_WAREHOUSE_MGR` (ghi), mọi vai trò nội bộ (đọc) |
| **UC03 — Lập Yêu cầu** | `YeuCauCapPhatController` | `/api/v1/allocations/requests/**` | `GET/POST /requests`, `PUT /requests/{maYc}`, `POST /requests/{maYc}/submit`, `POST /requests/{maYc}/cancel` | `ROLE_DEPT_STAFF` (ghi & phạm vi PB), `WAREHOUSE_MGR`/`WAREHOUSE_STAFF` (đọc) |
| **UC04 — Thẩm định** | `YeuCauCapPhatController` | `/api/v1/allocations/**` | `GET /approvals/pending`, `PUT /requests/{maYc}/decision` | `ROLE_WAREHOUSE_MGR` |
| **UC05 — Nhập kho** | `NhapKhoController` | `/api/v1/warehouse/imports/**` | `GET/POST /imports`, `GET /imports/{maPnk}` | `ROLE_WAREHOUSE_STAFF` (ghi), `WAREHOUSE_MGR` (đọc) |
| **UC06 — Xuất kho** | `XuatKhoController` | `/api/v1/warehouse/exports/**` | `GET/POST /exports`, `POST /exports/{maPxk}/handover`, `POST /exports/{maPxk}/cancel` | `ROLE_WAREHOUSE_STAFF` (tạo/hủy/ký), `ROLE_DEPT_STAFF` (ký nhận/đọc PB), `WAREHOUSE_MGR` (đọc) |
| **UC07 — Kiểm kê & BC** | `KiemKeBaoCaoController` | `/api/v1/inventory/audits/**`, `/api/v1/reports/**` | `audits` (`create`, `start`, `counts`, `explanations`, `recount`, `cancel`, `approve`, `export`), `reports` (`xnt`, `xnt/export`, `stock-cards`, `low-stock`, `allocations-by-dept`, `allocations-by-dept/export`) | `ROLE_WAREHOUSE_MGR` (mở/giải trình/duyệt/hủy/XNT/phòng ban), `ROLE_WAREHOUSE_STAFF` (đếm/thẻ kho/tồn thấp) |

### 4.2 Bảo mật & Giao dịch Đồng thời
- **JWT Stateless + BCrypt:** Mật khẩu băm bằng BCrypt (`BR01`), khóa tài khoản sau 5 lần sai (`BR03`), bắt buộc đổi mật khẩu lần đầu (`BR40`).
- **RBAC Guard:** Kiểm tra tại Spring Security Filter (`@PreAuthorize`) kết hợp `nhat_ky_kiem_toan` (`BR08`).
- **ACID & Row-Level Locking:** Mọi thao tác cộng/trừ/giữ chỗ tồn kho thực thi trong `@Transactional(isolation = READ_COMMITTED)` với `SELECT ... FOR UPDATE` trên `ton_kho(ma_kho, ma_vt)`.

### 4.3 Tóm tắt 41 Business Rules (`BR01`–`BR41`) & 07 Invariants (`INV-01`–`INV-07`)
- **41 Quy tắc nghiệp vụ (`BR01`–`BR41`):** Chi tiết đầy đủ tại [17-functional-model.md](specs/17-functional-model.md).
- **07 Bất biến miền (`INV-01`–`INV-07`):**
  - `INV-01`: `YeuCauCapPhat` phải có $\ge 1$ `ChiTietYeuCau`; nếu `TU_CHOI` bắt buộc `ly_do_tu_choi` khác rỗng.
  - `INV-02`: `0 <= so_luong_duyet <= so_luong_yeu_cau` (`BR34`, `BR38`).
  - `INV-03`: Cây `danh_muc` không tự tham chiếu và không tạo chu trình vòng (`BR11`).
  - `INV-04`: Định mức tồn tại kho thỏa `0 <= nguong_toi_thieu < nguong_toi_da` (`BR06`).
  - `INV-05`: `ton_kha_dung = so_luong_thuc_te - so_luong_da_giu_cho >= 0`, chống xuất âm (`BR21`).
  - `INV-06`: `muc_kiem_ke.chenh_lech = so_luong_thuc_te - so_luong_so_sach`; nếu `!= 0` bắt buộc giải trình (`BR28`).
  - `INV-07`: Cân đối XNT từ `the_kho`: `tong_ton_cuoi = tong_ton_dau + tong_nhap - tong_xuat` (`BR41`).

---

## 5. Design System UI/UX & Lộ trình Lập trình Theo Pha

### 5.1 Quy chuẩn UI/UX ([frontend/README.md](../frontend/README.md) · [prototype/index.html](../prototype/index.html))
- **Bảng màu chuẩn:** Primary `#1a73e8`, Deep Navy `#1E2761`, Success `#137333`, Warning `#F09300`, Danger `#D93025`, Canvas `#F8F9FA`, Text `#202124`.
- **Typography & Layout:** `Roboto`, lưới 12 cột bội số 8px, **15 biểu tượng chuẩn**, 05 phân hệ điều hướng.
- **Độ phân giải:** Desktop `>= 1280x720` và PDA quét mã Barcode/QR `>= 360x640`.

### 5.2 Lộ trình Lập trình (Phase 1..7 theo UC)
1. **Phase 0 — Hạ tầng & DB:** Khởi chạy PostgreSQL 16 (`:5432`), nạp [schema.sql](../database/schema.sql) và [seed-data.sql](../database/seed-data.sql), dựng khung Maven Spring Boot 3 (`pom.xml`), `AbstractDAM<T, ID>`, `foundation`, JWT/BCrypt.
2. **Phase 1 (`UC01`):** `PhongBan`, `NhanVien`, `TaiKhoan`, `VaiTro`, `Quyen`, `NhatKyKiemToan`, Auth/RBAC APIs & UI Quản trị.
3. **Phase 2 (`UC02`):** `DanhMuc` (CTE chống vòng lặp), `VatTu`, `Kho`, `ViTriKho` (4 cấp), ngưỡng Min/Max & UI Danh mục.
4. **Phase 3 (`UC03`):** `YeuCauCapPhat`, `ChiTietYeuCau`, đối chiếu `han_muc_ky`, sinh mã `YC-*` & thông báo.
5. **Phase 4 (`UC04`):** Hàng đợi `CHO_DUYET`, `LichSuPheDuyet`, giữ chỗ `so_luong_da_giu_cho` (`FOR UPDATE`), email SMTP (`:587`).
6. **Phase 5 (`UC05`):** `PhieuKhoFactory`, `PhieuNhapKho` (4 lý do + điều chuyển kho), `TonKhoService.congTonKho()`, ghi `the_kho` (+).
7. **Phase 6 (`UC06`):** `PhieuXuatKho` (gộp `ma_bbbg`, `xac_nhan_hai_ben`), `TonKhoService.truTonKho()`, `LowStockAlertObserver` (`v_canh_bao_ton_kho`), hoàn tất `HOAN_THANH`.
8. **Phase 7 (`UC07`):** `PhienKiemKe` (`idx_pkk_kho_trang_thai`), khóa kho `dang_khoa_kiem_ke`, đối soát `MucKiemKe`, tự sinh phiếu cân bằng `PCB-*`, báo cáo `v_bao_cao_xnt` (Excel/PDF) & đóng gói Docker (`infra/README.md`).
