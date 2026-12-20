# 13 - Thiết kế Cơ sở Dữ liệu (Database Design — PostgreSQL 16, 23 Bảng 3NF + 02 Views)

> **Hệ quản trị CSDL chuẩn**: **PostgreSQL 16** (TCP Port `5432` — đồng bộ tuyệt đối với Sơ đồ Triển khai `11-deployment-diagram.md`)  
> **Tên lược đồ**: `warehouse_db`  
> **Quy mô lược đồ**: **23 bảng quan hệ chuẩn hóa 3NF + 02 SQL Views (`v_canh_bao_ton_kho`, `v_bao_cao_xnt`) + 10 Indexes**  
> **Nguyên tắc miền nghiệp vụ**: Quản lý vật tư, thiết bị và kho hàng **nội bộ tổ chức** — **HOÀN TOÀN KHÔNG CÓ NGHIỆP VỤ MUA BÁN THƯƠNG MẠI**.

---

## 1. Phân tích So sánh & Lựa chọn Hệ quản trị Cơ sở Dữ liệu

Căn cứ **10 yêu cầu phi chức năng (`NFR01`–`NFR10`)** trong [01-system-request.md](./01-system-request.md), kiến trúc triển khai On-Premise (`Java 17 / Spring Boot 3`) tại [11-deployment-diagram.md](./11-deployment-diagram.md) và đặc thù nghiệp vụ **Quản lý Kho hàng & Vật tư Nội bộ** (tuyệt đối không có mua bán thương mại), nhóm tiến hành đánh giá các hệ quản trị CSDL phổ biến theo giáo trình `20222-ThietKeLuuTruCoDinh.pdf` (Slides 5–10):

| Tiêu chí đánh giá | **PostgreSQL 16 (RDBMS)** *(CHỌN)* | MySQL 8 (RDBMS) | MongoDB 7 (NoSQL Document) | Microsoft SQL Server (RDBMS) |
|:--|:--|:--|:--|:--|
| **Giao dịch ACID & Khóa mức dòng (`SELECT FOR UPDATE`)** | **Xuất sắc**: MVCC chuẩn mực, khóa mức dòng (`SELECT ... FOR UPDATE`) ổn định trên khóa chính phức hợp `(ma_kho, ma_vt)`, chống triệt để race-condition xuất âm kho khi $\ge 50$ người dùng thao tác đồng thời (`NFR05`). | Tốt (InnoDB), nhưng cơ chế Gap Lock/Next-Key Lock trên khóa phức hợp dễ gây deadlock hơn khi xuất/giữ chỗ đồng thời *(KHÔNG chọn)*. | Hạn chế: Transaction đa tài liệu chỉ chạy trên Replica Set và kém tối ưu khi phải khóa chéo nhiều bộ sưu tập (`ton_kho`, `the_kho`, `muc_xuat_kho`). | Tốt, hỗ trợ ACID đầy đủ nhưng mặc định khóa leo thang (Lock Escalation) có thể làm giảm thông lượng đồng thời nếu không tinh chỉnh. |
| **Toàn vẹn dữ liệu & Ràng buộc mức DB (`CHECK`, `FK`, `Composite PK`, `GENERATED`)** | **Đầy đủ & nghiêm ngặt**: Hỗ trợ nguyên bản `CHECK` phức tạp, `GENERATED ALWAYS AS (...) STORED` (`muc_kiem_ke.chenh_lech`), Partial Unique Index (`idx_pkk_kho_trang_thai`), `FK`, `UNIQUE`, `BIGSERIAL`, `NUMERIC(15,2)`, `BOOLEAN` thực thụ. | Hỗ trợ `FK` và `CHECK` (từ 8.0.16), nhưng không hỗ trợ Partial Unique Index trực tiếp như PostgreSQL và xử lý kiểu `BOOLEAN` là bí danh `TINYINT(1)` *(KHÔNG chọn)*. | Không có ràng buộc `FOREIGN KEY` và `CHECK` quan hệ ở mức lược đồ; rủi ro mất đồng bộ tham chiếu giữa chứng từ và thẻ kho. | Đầy đủ `CHECK`, `FK`, `Composite PK`, dùng `IDENTITY` thay cho `BIGSERIAL`. |
| **Truy vấn cây đệ quy & Báo cáo thống kê (`UC02`, `UC07`)** | **Mạnh mẽ**: Hỗ trợ chuẩn `WITH RECURSIVE` CTE cho cây phân cấp `danh_muc(ma_danh_muc_cha)` và SQL Views/Window Functions cho `v_bao_cao_xnt`, `v_canh_bao_ton_kho`. | Hỗ trợ `WITH RECURSIVE` từ bản 8.0, nhưng trình tối ưu hóa truy vấn phức tạp nhiều `JOIN` kém linh hoạt hơn PostgreSQL *(KHÔNG chọn)*. | Phải dùng `$graphLookup` và Aggregation Pipeline phức tạp, không tự nhiên cho báo cáo đối soát 3NF nhiều bảng. | Hỗ trợ CTE đệ quy và Window Functions tốt. |
| **Tương thích Java 17 / Spring Boot 3 / JPA & Triển khai Linux (`NFR09`)** | **Tối ưu**: JDBC Driver & `PostgreSQLDialect` chuẩn công nghiệp, kết hợp mượt mà với HikariCP (`maxConnections = 50`), `pg_dump` nén `.sql.gz` lúc `02:00 AM` và WAL Streaming Replication. | Phù hợp ứng dụng web phổ thông, nhưng hệ sinh thái triển khai trên Linux thuần doanh nghiệp/học thuật ưu tiên PostgreSQL *(KHÔNG chọn)*. | Phải dùng Spring Data MongoDB (không dùng được SQL/JDBC/DAM quan hệ chuẩn IT3120). | Tối ưu nhất trên Windows Server; trên Linux tốn tài nguyên RAM nền hơn và cấu hình nặng hơn. |
| **Chi phí bản quyền & Tự chủ hạ tầng (TCO)** | **0 đồng bản quyền** (PostgreSQL License mã nguồn mở tự do, không giới hạn dung lượng/CPU, không rủi ro khóa nhà cung cấp). | Miễn phí bản Community, nhưng bản Enterprise/tính năng mở rộng thuộc Oracle (dual-licensing) *(KHÔNG chọn)*. | Miễn phí bản Community (SSPL), hạn chế nếu tích hợp dịch vụ thương mại; bản Enterprise trả phí cao. | **Chi phí bản quyền cao** (bản Standard/Enterprise tính theo core), bản Express bị giới hạn 10 GB DB & 1.4 GB RAM. |

> **Kết luận lựa chọn**: Hệ thống thống nhất lựa chọn **CSDL Quan hệ (RDBMS) PostgreSQL 16** (`warehouse_db`, TCP Port `5432`) kết hợp tầng truy cập **Spring Data JPA / JDBC DAM** trên nền tảng **Java 17 / Spring Boot 3**. Lựa chọn này đáp ứng đồng thời tính toàn vẹn tuyệt đối của sổ cái `the_kho` và tồn kho `(ma_kho, ma_vt)`, khả năng chống xuất âm bằng `SELECT FOR UPDATE`, cột tính toán `GENERATED ALWAYS AS STORED`, truy vấn đệ quy danh mục, sao lưu tự động `NFR09` và chi phí bản quyền `0 đồng`.

---

## 2. Quy tắc Ánh xạ từ Mô hình Hướng Đối tượng sang CSDL Quan hệ (ORM Rules)

Theo giáo trình **IT3120 - Thiết kế Lưu trữ Cố định (`20222-ThietKeLuuTruCoDinh.pdf`, Slides 16–25)**, **27 lớp lĩnh vực** được ánh xạ sang **23 bảng 3NF + 02 SQL Views**:

| Quy tắc (Slides 16–17) | Nội dung áp dụng | Minh họa trong Hệ thống Internal WMS |
|:---|:---|:---|
| **R1 — Lớp $\rightarrow$ Bảng** | Ánh xạ mỗi lớp lĩnh vực cụ thể thành một bảng RDBMS thống nhất tên gọi. | `VatTu` $\rightarrow$ `vat_tu` (`ma_vt`, `ten_vt`), `Kho` $\rightarrow$ `kho`, `TheKho` $\rightarrow$ `the_kho`, `LichSuPheDuyet` $\rightarrow$ `lich_su_phe_duyet`. |
| **R2 — Thuộc tính $\rightarrow$ Cột** | Thuộc tính đơn trị ánh xạ thành cột của bảng; thuộc tính định danh duy nhất ánh xạ thành Khóa chính (PK). | `VatTu.maVT` $\rightarrow$ `vat_tu.ma_vt VARCHAR(30) PRIMARY KEY`; `TonKho` sử dụng khóa phức hợp `(ma_kho, ma_vt)`. |
| **R3 — Phương thức/Suy diễn** | Phương thức nghiệp vụ và thuộc tính suy diễn (`tonKhaDung`, `chenhLech`) ánh xạ tới tầng Service/Java hoặc cột tính toán `GENERATED ALWAYS AS ... STORED`. | `TonKho.layTonKhaDung()` xử lý ở `TonKhoServiceImpl`; `muc_kiem_ke.chenh_lech` dùng `INT GENERATED ALWAYS AS (so_luong_thuc_te - so_luong_so_sach) STORED`. |
| **R4 — Gộp 1-1 Tối ưu Truy vấn** | Gộp các cặp 1-1 gắn bó chặt chẽ vào cùng bảng để tránh `JOIN` dư thừa mà vẫn giữ chuẩn 3NF. | `DinhMucTonKho` $\rightarrow$ gộp vào `ton_kho` (`nguong_toi_thieu`, `nguong_toi_da`); `BienBanBanGiao` $\rightarrow$ gộp vào `phieu_xuat_kho` (`ma_bbbg`, `thoi_gian_ky_nhan`, `xac_nhan_hai_ben`); `BanKiemKe` $\rightarrow$ gộp vào `phien_kiem_ke` (`truong_ban_kk`, `thanh_vien_ban_kk`). |
| **R5 — Thuộc tính đa trị / Nhóm lặp** | Tách nhóm lặp dòng hàng hóa khỏi chứng từ gốc thành bảng chi tiết riêng, gắn FK về bảng gốc (`ON DELETE CASCADE`). | `YeuCauCapPhat` $\rightarrow$ `chi_tiet_yeu_cau`; `PhieuNhapKho` $\rightarrow$ `muc_nhap_kho`; `PhieuXuatKho` $\rightarrow$ `muc_xuat_kho`; `PhienKiemKe` $\rightarrow$ `muc_kiem_ke`. |
| **R6 — Liên kết Nhiều-Nhiều (* - *)** | Ánh xạ thành bảng liên kết (Junction Table) chứa PK phức hợp từ 2 FK trỏ về 2 bảng gốc. | `TaiKhoan (*) -- (*) VaiTro` $\rightarrow$ `tai_khoan_vai_tro`; `VaiTro (*) -- (*) Quyen` $\rightarrow$ `vai_tro_quyen`. |
| **R7 — Liên kết hỗn hợp (1 - *)** | Sao chép PK phía "1" làm FK ở bảng phía "Nhiều". | `DanhMuc (1) -- (*) VatTu` $\rightarrow$ `vat_tu.ma_danh_muc`; `TaiKhoan (1) -- (*) NhatKyKiemToan` $\rightarrow$ `nhat_ky_kiem_toan.ten_dang_nhap`. |
| **R8b — Kế thừa `PhieuKho` & Thực thể Suy diễn** | Tách lớp cha trừu tượng `PhieuKho` thành 2 bảng cụ thể (`phieu_nhap_kho`, `phieu_xuat_kho`, đồng thời ánh xạ `PhieuCanBangKho` qua `ma_phien_kiem_ke`); hiện thực hóa thực thể suy diễn bằng **02 SQL Views**. | `CanhBaoTonKho` $\rightarrow$ `v_canh_bao_ton_kho`; `BaoCaoXNT` $\rightarrow$ `v_bao_cao_xnt`. |

---

## 3. Bảng Ánh xạ Đầy đủ 23 Bảng 3NF & 02 Views (`warehouse_db`)

| STT | Bảng / View CSDL | Lớp Lĩnh vực | Lớp DAM | Cột chính, Khóa & Ràng buộc CHECK |
|:---:|:---|:---|:---|:---|
| 1 | `phong_ban` | `PhongBan` | `PhongBanDAM` | `ma_phong_ban` (PK), `ten_phong_ban` (NN), `dien_thoai`, `dia_diem`, `han_muc_ky` `NUMERIC(15,2) >= 0`, `trang_thai` |
| 2 | `nhan_vien` | `NhanVien` | `NhanVienDAM` | `ma_nv` (PK), `ho_ten` (NN), `cccd` (UQ,NN), `email` (UQ,NN), `dien_thoai` (NN), `chuc_vu`, `ma_phong_ban` (FK $\rightarrow$ `phong_ban`), `trang_thai` |
| 3 | `tai_khoan` | `TaiKhoan` | `TaiKhoanDAM` | `ten_dang_nhap` (PK), `mat_khau_hash` (NN), `ma_nv` (FK,UQ), `so_lan_sai` `INT DEFAULT 0`, `bat_buoc_doi_mk` `BOOL DEFAULT TRUE`, `trang_thai` (`HOAT_DONG`/`BI_KHOA`/`NGUNG_HOAT_DONG`) |
| 4 | `vai_tro` | `VaiTro` | `VaiTroDAM` | `ma_vai_tro` (PK), `ten_vai_tro` (NN), `mo_ta` |
| 5 | `quyen` | `Quyen` | `QuyenDAM` | `ma_quyen` (PK), `ten_quyen` (NN), `phan_he` (NN) |
| 6 | `tai_khoan_vai_tro` | *(M:N TK–VT)* | `TaiKhoanDAM` | `ten_dang_nhap` (PK,FK $\rightarrow$ `tai_khoan`), `ma_vai_tro` (PK,FK $\rightarrow$ `vai_tro`) |
| 7 | `vai_tro_quyen` | *(M:N VT–Q)* | `VaiTroDAM` | `ma_vai_tro` (PK,FK $\rightarrow$ `vai_tro`), `ma_quyen` (PK,FK $\rightarrow$ `quyen`) |
| 8 | `nhat_ky_kiem_toan` | `NhatKyKiemToan` | `NhatKyKiemToanDAM` | `ma_log` `BIGSERIAL` (PK), `ten_dang_nhap` (FK), `hanh_dong` (NN), `doi_tuong`, `dia_chi_ip`, `thoi_diem` `TIMESTAMP` |
| 9 | `danh_muc` | `DanhMuc` | `DanhMucDAM` | `ma_danh_muc` (PK), `ten_danh_muc` (NN), `mo_ta`, `ma_danh_muc_cha` (FK $\rightarrow$ `danh_muc`) \| `CHECK (cha IS NULL OR cha <> ma_danh_muc)` |
| 10 | `vat_tu` | `VatTu` | `VatTuDAM` | `ma_vt` (PK), `ten_vt` (NN), `don_vi_tinh` (NN), `quy_cach`, `hinh_anh_url`, `ma_danh_muc` (FK $\rightarrow$ `danh_muc`), `trang_thai` |
| 11 | `kho` | `Kho` | `KhoDAM` | `ma_kho` (PK), `ten_kho` (NN), `dia_chi` (NN), `so_dien_thoai`, `ma_quan_ly` (FK $\rightarrow$ `nhan_vien`) |
| 12 | `vi_tri_kho` | `ViTriKho` | `ViTriKhoDAM` | `ma_vi_tri` (PK), `ma_kho` (FK $\rightarrow$ `kho`), `day_ke` (NN), `ke` (NN), `tang` (NN), `o_ke` (NN) \| `UQ(ma_kho,day_ke,ke,tang,o_ke)` |
| 13 | `ton_kho` | `TonKho` + `DinhMucTonKho` | `TonKhoDAM` | `ma_kho` (PK,FK), `ma_vt` (PK,FK), `so_luong_thuc_te` `INT >= 0`, `so_luong_da_giu_cho` `INT >= 0`, `nguong_toi_thieu >= 0`, `nguong_toi_da`, `dang_khoa_kiem_ke` `BOOL` \| `CHECK (thuc_te >= giu_cho & min < max)` |
| 14 | `the_kho` | `TheKho` | `TheKhoDAM` | `ma_the_kho` `BIGSERIAL` (PK), `ma_kho` (FK), `ma_vt` (FK), `loai_giao_dich`, `so_luong_phat_sinh`, `ton_sau_giao_dich`, `ma_chung_tu`, `thoi_diem` |
| 15 | `yeu_cau_cap_phat` | `YeuCauCapPhat` | `YeuCauCapPhatDAM` | `ma_yeu_cau` (PK), `ma_phong_ban` (FK), `ma_nv_yeu_cau` (FK), `ngay_yeu_cau`, `ngay_mong_muon_nhan`, `muc_dich_su_dung` (NN), `ly_do_tu_choi`, `trang_thai` \| `CHECK (ngay_nhan >= ngay_yc & TU_CHOI => ly_do NN)` |
| 16 | `chi_tiet_yeu_cau` | `ChiTietYeuCau` | `YeuCauCapPhatDAM` | `id` `BIGSERIAL` (PK), `ma_yeu_cau` (FK `ON DELETE CASCADE`), `ma_vt` (FK), `so_luong_yeu_cau > 0`, `so_luong_duyet` \| `CHECK (0 <= duyet <= yc)` |
| 17 | `lich_su_phe_duyet` | `LichSuPheDuyet` | `LichSuPheDuyetDAM` | `ma_lich_su` `BIGSERIAL` (PK), `ma_yeu_cau` (FK), `ma_nv_duyet` (FK), `quyet_dinh` (NN), `ghi_chu`, `thoi_diem` |
| 18 | `phieu_nhap_kho` | `PhieuNhapKho` | `PhieuNhapKhoDAM` | `ma_phieu_nhap` (PK), `ma_kho` (FK), `ma_kho_nguon` (FK), `ma_nv_nhap` (FK), `ma_phien_kiem_ke` (FK), `ly_do_nhap` (NN), `ngay_nhap`, `trang_thai` |
| 19 | `muc_nhap_kho` | `MucNhapKho` | `PhieuNhapKhoDAM` | `id` `BIGSERIAL` (PK), `ma_phieu_nhap` (FK `CASCADE`), `ma_vt` (FK), `ma_vi_tri` (FK), `so_luong_giao > 0`, `so_luong_thuc_nhan > 0` |
| 20 | `phieu_xuat_kho` | `PhieuXuatKho` + `BienBanBanGiao` | `PhieuXuatKhoDAM` | `ma_phieu_xuat` (PK), `ma_kho` (FK), `ma_yeu_cau` (FK), `ma_kho_nhan` (FK), `ma_phong_ban_nhan` (FK), `ma_phien_kiem_ke` (FK), `ly_do_xuat`, `ma_bbbg`, `thoi_gian_ky_nhan`, `xac_nhan_hai_ben` `BOOL`, `trang_thai` |
| 21 | `muc_xuat_kho` | `MucXuatKho` | `PhieuXuatKhoDAM` | `id` `BIGSERIAL` (PK), `ma_phieu_xuat` (FK `CASCADE`), `ma_vt` (FK), `ma_vi_tri` (FK), `so_luong_duyet >= 0`, `so_luong_thuc_xuat > 0` |
| 22 | `phien_kiem_ke` | `PhienKiemKe` + `BanKiemKe` | `PhienKiemKeDAM` | `ma_phien` (PK), `ma_kho` (FK), `truong_ban_kk` (FK $\rightarrow$ `nhan_vien`), `thanh_vien_ban_kk` `TEXT`, `ngay_bat_dau`, `ngay_hoan_tat`, `pham_vi`, `trang_thai` |
| 23 | `muc_kiem_ke` | `MucKiemKe` | `PhienKiemKeDAM` | `id` `BIGSERIAL` (PK), `ma_phien` (FK `CASCADE`), `ma_vt` (FK), `so_luong_so_sach >= 0`, `so_luong_thuc_te >= 0`, `chenh_lech INT GENERATED ALWAYS AS (so_luong_thuc_te - so_luong_so_sach) STORED`, `ly_do_chenh_lech` |
| **V1** | `v_canh_bao_ton_kho` | `CanhBaoTonKho` | *(SQL View)* | `SELECT ma_kho, ma_vt, so_luong_thuc_te, nguong_toi_thieu FROM ton_kho WHERE so_luong_thuc_te <= nguong_toi_thieu` |
| **V2** | `v_bao_cao_xnt` | `BaoCaoXNT` | *(SQL View)* | Tổng hợp từ `the_kho` theo kỳ: `tong_ton_cuoi = tong_ton_dau + tong_nhap - tong_xuat` (`INV-07` / `BR41`) |

---

## 4. Chứng minh Chuẩn hóa Dữ liệu (3NF Normalization Proof)

Toàn bộ 23 bảng trong lược đồ `warehouse_db` đều đạt **Chuẩn 3NF (Third Normal Form)** theo lý thuyết thiết kế CSDL (`20222-ThietKeLuuTruCoDinh.pdf`, Slides 35–42):

1. **Đạt Dạng chuẩn 1 (1NF)**:
   - Mọi cột chỉ lưu giá trị nguyên tố (Atomic), không có thuộc tính đa trị hay mảng lặp.
   - Danh sách mặt hàng trên phiếu được tách thành bảng chi tiết (`chi_tiet_yeu_cau`, `muc_nhap_kho`, `muc_xuat_kho`, `muc_kiem_ke`); danh sách vai trò và quyền tách qua `tai_khoan_vai_tro` và `vai_tro_quyen`.
2. **Đạt Dạng chuẩn 2 (2NF)**:
   - Tất cả các bảng đều đạt 1NF và mọi thuộc tính không khóa phụ thuộc hàm **toàn phần** vào toàn bộ khóa chính.
   - Kiểm chứng bảng khóa phức hợp `ton_kho(ma_kho, ma_vt)`: các cột `so_luong_thuc_te`, `so_luong_da_giu_cho`, `nguong_toi_thieu`, `nguong_toi_da`, `dang_khoa_kiem_ke`, `ngay_cap_nhat` đều xác định duy nhất bởi cặp `(ma_kho, ma_vt)` (định mức tồn an toàn thiết lập riêng cho từng vật tư tại từng kho, đáp ứng `INV-04`), không phụ thuộc bộ phận vào riêng `ma_kho` hay riêng `ma_vt`.
   - Các bảng liên kết `tai_khoan_vai_tro(ten_dang_nhap, ma_vai_tro)` và `vai_tro_quyen(ma_vai_tro, ma_quyen)` chỉ chứa toàn khóa.
3. **Đạt Dạng chuẩn 3 (3NF)**:
   - Mọi bảng đạt 2NF và **không tồn tại phụ thuộc bắc cầu (Transitive Dependency)** giữa các thuộc tính không khóa:
     - Trong `nhan_vien`: thông tin phòng ban (`ten_phong_ban`, `dia_diem`, `han_muc_ky`) tách sang `phong_ban`, chỉ giữ FK `ma_phong_ban`.
     - Trong `vat_tu`: `ten_danh_muc` tách sang `danh_muc`, chỉ giữ FK `ma_danh_muc`.
     - Trong `yeu_cau_cap_phat`, `lich_su_phe_duyet`, `phieu_nhap_kho`, `phieu_xuat_kho`: không lưu lặp lại `ho_ten`, `dien_thoai`, `ten_phong_ban` mà tham chiếu qua FK `ma_nv_*`, `ma_phong_ban*`.
     - Các thực thể suy diễn (`CanhBaoTonKho`, `BaoCaoXNT`) được hiện thực hóa bằng 02 SQL Views (`v_canh_bao_ton_kho`, `v_bao_cao_xnt`), loại bỏ hoàn toàn dữ liệu tổng hợp dư thừa trong bảng vật lý; `the_kho.ton_sau_giao_dich` là ảnh chụp sổ cái kế toán kho bất biến tại thời điểm ghi sổ.

---

## 5. Kịch bản DDL SQL PostgreSQL 16 (23 Bảng + 02 Views + 10 Indexes)

- Tệp DDL thực thi đầy đủ tại: [schema.sql](../../database/schema.sql)  
- Tệp dữ liệu mẫu kiểm thử đầy đủ tại: [seed-data.sql](../../database/seed-data.sql)  
- Hướng dẫn khởi tạo & kiểm tra: [database/README.md](../../database/README.md)

> **Lưu ý thứ tự khởi tạo khóa ngoại**: Trong `database/schema.sql`, bảng `phien_kiem_ke` được tạo **trước** `phieu_nhap_kho` và `phieu_xuat_kho` để bảo đảm tham chiếu khóa ngoại `ma_phien_kiem_ke` cho các phiếu cân bằng kho (`PCB-*`).

---

## 6. Danh mục 10 Chỉ mục (Indexes) Tối ưu Truy vấn

| STT | Tên Chỉ mục | Bảng & Cột đánh chỉ mục | Mục đích tối ưu |
|:---:|:---|:---|:---|
| 1 | `idx_vat_tu_danh_muc` | `vat_tu(ma_danh_muc)` | Lọc vật tư theo nhóm cây danh mục (`UC02`) |
| 2 | `idx_vat_tu_trang_thai` | `vat_tu(trang_thai)` | Lọc vật tư đang lưu hành (`DANG_SU_DUNG`) khi tạo phiếu (`UC03`, `UC05`) |
| 3 | `idx_ton_kho_thuc_te` | `ton_kho(so_luong_thuc_te)` | Quét nhanh vật tư chạm ngưỡng tồn thấp qua `v_canh_bao_ton_kho` (`UC06`) |
| 4 | `idx_yeu_cau_trang_thai` | `yeu_cau_cap_phat(trang_thai)` | Lọc hàng đợi `CHO_DUYET` cho Quản lý kho và `DA_DUYET` cho Thủ kho (`UC04`, `UC06`) |
| 5 | `idx_yeu_cau_phong_ban` | `yeu_cau_cap_phat(ma_phong_ban)` | Thống kê và theo dõi lịch sử đề nghị theo phòng ban (`UC03`, `UC07`) |
| 6 | `idx_the_kho_thoi_diem` | `the_kho(thoi_diem)` | Truy xuất lịch sử Thẻ kho và tổng hợp báo cáo `v_bao_cao_xnt` (`UC07`) |
| 7 | `idx_pnk_ngay_nhap` | `phieu_nhap_kho(ngay_nhap)` | Tổng hợp báo cáo nhập kho theo khoảng thời gian kỳ (`UC07`) |
| 8 | `idx_pxk_ngay_xuat` | `phieu_xuat_kho(ngay_xuat)` | Tổng hợp sản lượng xuất kho theo ngày/tháng/quý (`UC07`) |
| 9 | `idx_audit_log_thoi_diem` | `nhat_ky_kiem_toan(thoi_diem)` | Tra cứu nhật ký kiểm toán an toàn theo mốc thời gian (`UC01`) |
| 10 | `idx_pkk_kho_trang_thai` | **Unique Partial Index** trên `phien_kiem_ke(ma_kho)` `WHERE trang_thai IN ('MOI_TAO', 'DANG_KIEM_DEM', 'CHO_DUYET_KQ')` | Bảo đảm mức CSDL cho quy tắc `BR26`: mỗi kho chỉ mở tối đa **01 phiên kiểm kê** tại một thời điểm (`UC07`) |

---

## 7. Sơ đồ Thực thể Liên kết Mức Vật lý theo Ký pháp Hướng Đối tượng (OO Physical ERD)

Tuân thủ chuẩn giáo trình **IT3120 (`Tk4-CoSoDuLieu.pdf` & `20222-ThietKeLuuTruCoDinh.pdf`, Slides 47–59)**, lược đồ vật lý `warehouse_db` được biểu diễn bằng **ký pháp hướng đối tượng UML 2.5**:

- **Lớp Bảng (`class ... <<Table>>`)**: Mỗi bảng PostgreSQL 16 là một lớp UML khuôn mẫu `<<Table>>` kèm cột khóa chính `<<PK>>`, khóa ngoại `<<FK>>`, ràng buộc `<<CHECK>>` và các chỉ mục `idx_*`.
- **Quan hệ Hướng Đối tượng UML**: Hợp thành (`*--`) cho các bảng chi tiết phụ thuộc vòng đời vào bảng cha (`yeu_cau_cap_phat *-- chi_tiet_yeu_cau`, `phieu_nhap_kho *-- muc_nhap_kho`, `phieu_xuat_kho *-- muc_xuat_kho`, `phien_kiem_ke *-- muc_kiem_ke`, `kho *-- vi_tri_kho`, `tai_khoan *-- tai_khoan_vai_tro`, `vai_tro *-- vai_tro_quyen`) và liên kết kèm bản số (`1`, `0..1`, `0..*`, `1..*`).

![Sơ đồ Thực thể Liên kết Mức Vật lý theo Ký pháp Hướng Đối tượng](../diagrams/database-physical-oo-erd.png)

- File mã nguồn PlantUML (OO Physical ERD — Chuẩn UML): [database-physical-oo-erd.puml](../plantuml/database-physical-oo-erd.puml)

### 7.1 Sơ đồ Thực thể Quan hệ Dạng Bảng (Tham chiếu bổ sung)

![Sơ đồ CSDL](../diagrams/database-design.png)

- File mã nguồn PlantUML: [database-design.puml](../plantuml/database-design.puml)
- Render lại đồ họa bằng script: [render-diagrams.bat](../scripts/render-diagrams.bat) (cấu hình `%PLANTUML_JAR%`).
