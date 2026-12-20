# 05 - Biểu đồ Lớp Mô hình Lĩnh vực (Domain Model Class Diagram)

> **Học phần**: IT3120 - Phân tích và Thiết kế Hệ thống Thông tin  
> **Viện Công nghệ Thông tin và Truyền thông - Đại học Bách Khoa Hà Nội (HUST)**  
> **Đề tài**: Hệ thống Quản lý Vật tư và Kho hàng Nội bộ Tổ chức (Internal WMS - Nhóm 8)  
> **Thành viên Phụ trách chính**: Nguyễn Trung Ngân (Lead Database & Domain Architect)  
> **Tài liệu Kiến trúc Tổng thể**: Xem thêm tại [ARCHITECTURE.md](../ARCHITECTURE.md) · [Báo cáo Chuẩn 7-Chain-Quản lý kho.docx](../../report/7-Chain-Qu%E1%BA%A3n%20l%C3%BD%20kho.docx)

---

## 1. Giới thiệu và Cơ sở Lý thuyết

Theo giáo trình **IT3120 - Mô hình hóa Cấu trúc (Structural Modeling)** và quy chuẩn UML 2.5, biểu đồ lớp lĩnh vực (Domain Model Class Diagram) nhằm mục đích mô hình hóa các khái niệm, thực thể và sự kiện có thực trong bài toán nghiệp vụ mà không phụ thuộc vào công nghệ triển khai (chưa bao gồm Controller, Service, DAM/DAO hay các thành phần Giao diện).

### Phương pháp trích xuất lớp áp dụng:
1. **Phân tích ngữ nghĩa văn bản (Textual Analysis / Noun Extraction)**:
   - Danh từ chỉ thực thể/lớp: `VatTu`, `Kho`, `PhongBan`, `NhanVien`, `PhieuNhapKho`, `PhieuXuatKho`, `YeuCauCapPhat`, `PhienKiemKe`.
   - Động từ chỉ thao tác/hành vi: `kiemTraTonKhaDung()`, `canhBaoNguong()`, `chotSoDu()`, `xacNhanBanGiao()`.
   - Tính từ chỉ trạng thái/thuộc tính: `trangThai`, `nguongTonKho`, `soLuongThucNhan`.
2. **Các mẫu phân tích chuẩn (Analysis Patterns)**:
   - **Party - Place - Transaction pattern**: 
     - Bên tham gia (Party): `PhongBan`, `NhanVien`.
     - Địa điểm (Place): `Kho`, `ViTriKho`.
     - Giao dịch (Transaction): `YeuCauCapPhat`, `PhieuNhapKho`, `PhieuXuatKho`, `PhienKiemKe`.
   - **Order Pattern (Header - Line Item)**: Quan hệ Hợp thành mạnh (`Composition 1 *-- 1..*`):
     - `YeuCauCapPhat 1 *-- 1..* ChiTietYeuCau`
     - `PhieuNhapKho 1 *-- 1..* MucNhapKho`
     - `PhieuXuatKho 1 *-- 1..* MucXuatKho`
     - `PhienKiemKe 1 *-- 1..* MucKiemKe`
   - **Catalog - Item Pattern**: `DanhMuc` (mô tả phân nhóm trừu tượng) - `VatTu` (mặt hàng cụ thể).
   - **Association Class Pattern**: `TonKho` là lớp liên kết lưu trữ số lượng tồn giữa `Kho` và `VatTu`.
   - **Reflexive Association Pattern**: Cây danh mục tự quy chiếu `DanhMuc 0..1 --> * DanhMuc`.

---

## 2. Biểu đồ Lớp Mô hình Lĩnh vực Toàn cục (Mermaid Class Diagram)

```mermaid
classDiagram
    direction TB

    %% 1. Phân hệ Vật tư & Danh mục
    class DanhMuc {
        - maDanhMuc: String
        - tenDanhMuc: String
        - moTa: String
        + layDanhMucCon(): List~DanhMuc~
        + kiemTraKhongLapVong(): Boolean
    }

    class VatTu {
        - maVT: String
        - tenVT: String
        - donViTinh: String
        - quyCach: String
        - nguongTonKho: Integer
        - hinhAnhURL: String
        - trangThai: TrangThaiVT
        + layThongTin(): VatTu
        + capNhatThongSo(): void
        + kiemTraCanhBaoTon(): Boolean
    }

    class TrangThaiVT {
        <<enumeration>>
        DANG_SU_DUNG
        TAM_NGUNG
        NGUNG_SU_DUNG
    }

    %% 2. Phân hệ Kho bãi & Vị trí & Tồn kho
    class Kho {
        - maKho: String
        - tenKho: String
        - diaChi: String
        - dienThoai: String
        - loaiKho: String
        + layDanhSachTonKho(): List~TonKho~
        + kiemTraTrangThaiKho(): Boolean
    }

    class ViTriKho {
        - maViTri: String
        - khuVuc: String
        - dayKe: String
        - tangKe: String
        - oKe: String
        + dinhViToaDo(): String
    }

    class TonKho {
        - soLuong: Integer
        - soLuongDaGiuCho: Integer
        - ngayCapNhat: DateTime
        - dangKhoaKiemKe: Boolean
        + layTonKhaDung(): Integer
        + tangTon(sl: Integer): void
        + giamTon(sl: Integer): void
        + kiemTraXuatAm(sl: Integer): Boolean
    }

    class DinhMucTonKho {
        - nguongToiThieu: Integer
        - nguongToiDa: Integer
        - ngayApDung: Date
        + kiemTraViPham(sl: Integer): String
    }

    class TheKho {
        - maGiaoDich: String
        - ngayGhiSo: DateTime
        - loaiPhatSinh: String
        - soLuongBienDong: Integer
        - tonLuyKeSauGD: Integer
        - maChungTuCanCu: String
        + ghiNhanBienDong(): void
    }

    %% 3. Phân hệ Yêu cầu & Cấp phát
    class PhongBan {
        - maPhongBan: String
        - tenPhongBan: String
        - dienThoai: String
        - diaDiem: String
        - dinhMucKyHienTai: Double
        - chiPhiDaDung: Double
        - trangThai: String
        + kiemTraHanMucConLai(): Boolean
    }

    class YeuCauCapPhat {
        - maYeuCau: String
        - ngayYeuCau: Date
        - ngayDuyet: Date
        - mucDichSuDung: String
        - lyDoTuChoi: String
        - trangThai: TrangThaiYeuCau
        + tinhTongSoLuong(): Integer
        + guiYeuCau(): void
        + pheDuyet(slDuyet: Integer): void
        + tuChoi(lyDo: String): void
    }

    class ChiTietYeuCau {
        - maChiTiet: String
        - soLuongYeuCau: Integer
        - soLuongDuyet: Integer
        - ghiChu: String
        + kiemTraSoLuongDuyet(): Boolean
    }

    class TrangThaiYeuCau {
        <<enumeration>>
        MOI_TAO
        CHO_DUYET
        DA_DUYET
        TU_CHOI
        DANG_XUAT_KHO
        HOAN_THANH
        DA_HUY
    }

    %% 4. Phân hệ Nhập kho & Điều chuyển
    class PhieuNhapKho {
        - maPhieuNhap: String
        - ngayNhap: DateTime
        - lyDoNhap: LyDoNhap
        - nguonNhap: String
        - soChungTuGoc: String
        - trangThai: TrangThaiPhieu
        - ghiChu: String
        + xacNhanNhapKho(): void
        + huyPhieu(): void
    }

    class MucNhapKho {
        - maMucNhap: String
        - soLuongGiao: Integer
        - soLuongThucNhan: Integer
        - viTriKeCungCap: String
        - tinhTrangVatTu: String
        + tinhSaiLech(): Integer
    }

    class LyDoNhap {
        <<enumeration>>
        PHAN_BO_CAP_TREN
        HOAN_NHAP_PHONG_BAN
        CHUYEN_KHO_DEN
        CAN_DOI_KIEM_KE
    }

    %% 5. Phân hệ Xuất kho & Bàn giao
    class PhieuXuatKho {
        - maPhieuXuat: String
        - ngayXuat: DateTime
        - lyDoXuat: LyDoXuat
        - maYeuCauCanCu: String
        - nguoiNhanHang: String
        - trangThai: TrangThaiPhieu
        - ghiChu: String
        + kiemTraChongXuatAm(): Boolean
        + xacNhanXuatVaBanGiao(): void
    }

    class MucXuatKho {
        - maMucXuat: String
        - soLuongYeuCau: Integer
        - soLuongThucXuat: Integer
        - viTriLayHang: String
        - ghiChu: String
    }

    class BienBanBanGiao {
        - maBienBan: String
        - ngayBanGiao: DateTime
        - chuKyBenGiao: String
        - chuKyBenNhan: String
        - tinhTrangHienVat: String
        + xacNhanBanGiaoHaiBen(): void
    }

    class CanhBaoTonKho {
        - maCanhBao: String
        - thoiDiemPhat: DateTime
        - tonHienTai: Integer
        - nguongMin: Integer
        - mucDoUuTien: String
        + guiThongBaoThuKho(): void
    }

    class LyDoXuat {
        <<enumeration>>
        CAP_PHAT_PHONG_BAN
        CHUYEN_KHO_DI
        THANH_LY_HUY
        CAN_DOI_KIEM_KE
    }

    class TrangThaiPhieu {
        <<enumeration>>
        MOI_TAO
        DA_XAC_NHAN
        DA_HUY
    }

    %% 6. Phân hệ Kiểm kê
    class PhienKiemKe {
        - maPhien: String
        - ngayBatDau: DateTime
        - ngayKetThuc: DateTime
        - phamViKiemKe: String
        - trangThai: TrangThaiKiemKe
        - ghiChu: String
        + chotSoDuSoSach(): void
        + dongPhienKiemKe(): void
        + taoPhieuCanBang(): void
    }

    class MucKiemKe {
        - maMuc: String
        - soLuongSoSach: Integer
        - soLuongThucTe: Integer
        - chenhLech: Integer
        - loaiChenhLech: LoaiChenhLech
        - lyDoChenhLech: String
        + tinhChenhLech(): void
    }

    class PhieuCanBangKho {
        - maPhieuDieuChinh: String
        - loaiDieuChinh: String
        - ngayTao: Date
        - lyDo: String
        + thucHienCanBangTon(): void
    }

    class BaoCaoXNT {
        - maBaoCao: String
        - kyBaoCao: String
        - tongTonDau: Integer
        - tongNhap: Integer
        - tongXuat: Integer
        - tongTonCuoi: Integer
        + xuatBaoCaoExcel(): File
        + xuatBaoCaoPDF(): File
    }

    class TrangThaiKiemKe {
        <<enumeration>>
        DANG_KIEM_DEM
        CHO_GIAI_TRINH
        DA_PHE_DUYET
        DA_HUY
    }

    class LoaiChenhLech {
        <<enumeration>>
        KHOP
        THUA
        THIEU
    }

    %% 7. Phân hệ Nhân sự & Phân quyền RBAC
    class NhanVien {
        - maNV: String
        - hoTen: String
        - ngaySinh: Date
        - gioiTinh: String
        - diaChi: String
        - dienThoai: String
        - email: String
        - chucVu: String
        - trangThai: String
        + layThongTinChiTiet(): NhanVien
    }

    class TaiKhoan {
        - tenDangNhap: String
        - matKhauHash: String
        - trangThai: TrangThaiTaiKhoan
        - lanDangNhapCuoi: DateTime
        + kiemTraMatKhau(mk: String): Boolean
        + doiMatKhau(mkMoi: String): void
        + khoaTaiKhoan(): void
    }

    class VaiTro {
        - maVaiTro: String
        - tenVaiTro: String
        - moTa: String
    }

    class Quyen {
        - maQuyen: String
        - tenQuyen: String
        - moTa: String
        - phanHe: String
    }

    class NhatKyKiemToan {
        - maLog: String
        - thoiDiem: DateTime
        - hanhDong: String
        - chiTietThayDoi: String
        - ipAddress: String
    }

    class TrangThaiTaiKhoan {
        <<enumeration>>
        HOAT_DONG
        TAM_KHOA
        CHO_KICH_HOAT
    }

    %% Mối quan hệ
    DanhMuc "0..1" --> "*" DanhMuc : danhMucCha
    DanhMuc "1" -- "*" VatTu : phanLoai
    Kho "1" *-- "1..*" ViTriKho : quanLyViTri
    Kho "1" -- "*" TonKho : coTonKho
    VatTu "1" -- "*" TonKho : theoDoiTon
    ViTriKho "0..1" -- "*" TonKho : luuCattToaDo
    VatTu "1" -- "*" DinhMucTonKho : apDungDinhMuc
    Kho "1" -- "*" DinhMucTonKho : thietLapTaiKho
    TonKho "1" ..> "*" TheKho : ghiVatSoGiaoDich
    TonKho "1" ..> "0..1" CanhBaoTonKho : phatCanhBaoKhiThap

    PhongBan "1" -- "*" YeuCauCapPhat : lapDeNghi
    NhanVien "1" -- "*" YeuCauCapPhat : canBoTaoPhieu
    NhanVien "0..1" -- "*" YeuCauCapPhat : canBoThamDinhDuyet
    YeuCauCapPhat "1" *-- "1..*" ChiTietYeuCau : gomCacDong
    ChiTietYeuCau "*" -- "1" VatTu : chiDinhVatTu

    Kho "1" -- "*" PhieuNhapKho : khoTiepNhan
    Kho "0..1" -- "*" PhieuNhapKho : khoNguonDieuChuyen
    NhanVien "1" -- "*" PhieuNhapKho : thuKhoLapPhieu
    PhongBan "0..1" -- "*" PhieuNhapKho : phongBanHoanNhap
    PhieuNhapKho "1" *-- "1..*" MucNhapKho : baoGom
    MucNhapKho "*" -- "1" VatTu : nhapMatHang
    PhieuNhapKho "1" ..> "1..*" TheKho : sinhGiaoDichTangTon

    Kho "1" -- "*" PhieuXuatKho : khoXuatPhat
    Kho "0..1" -- "*" PhieuXuatKho : khoDichDen
    NhanVien "1" -- "*" PhieuXuatKho : thuKhoXuat
    PhongBan "0..1" -- "*" PhieuXuatKho : donViNhanCapPhat
    YeuCauCapPhat "0..1" -- "0..1" PhieuXuatKho : canCuXuat
    PhieuXuatKho "1" *-- "1..*" MucXuatKho : baoGom
    MucXuatKho "*" -- "1" VatTu : xuatMatHang
    PhieuXuatKho "1" -- "1" BienBanBanGiao : lapBienBanKyNhan
    PhieuXuatKho "1" ..> "1..*" TheKho : sinhGiaoDichGiamTon

    Kho "1" -- "*" PhienKiemKe : diaDiemKiemKe
    NhanVien "1..*" -- "*" PhienKiemKe : hoiDongKiemKe
    PhienKiemKe "1" *-- "1..*" MucKiemKe : baoGom
    MucKiemKe "*" -- "1" VatTu : doiSoatMatHang
    PhienKiemKe "1" -- "0..*" PhieuCanBangKho : sinhLenhCanBang
    PhieuCanBangKho "1" ..> "1..*" TonKho : dieuChinhSoLuong
    Kho "1" -- "*" BaoCaoXNT : ketXuatBaoCao

    PhongBan "1" -- "*" NhanVien : trucThuoc
    NhanVien "1" -- "*" Kho : thuKhoPhuTrach
    NhanVien "1" -- "0..1" TaiKhoan : soHuuTaiKhoan
    TaiKhoan "*" -- "*" VaiTro : duocGanVaiTro
    VaiTro "*" -- "*" Quyen : gomCacQuyen
    TaiKhoan "1" -- "*" NhatKyKiemToan : ghiNhanThaoTac
```

---

## 3. Bảng Chi tiết Thuộc tính và Phương thức

| Tên Lớp | Thuộc tính Chính | Phương thức / Trách nhiệm Khái niệm | Mẫu Phân tích Áp dụng |
|:---|:---|:---|:---|
| **VatTu** | `maVT`, `tenVT`, `donViTinh`, `quyCach`, `nguongTonKho`, `trangThai` | `layThongTin()`, `capNhatThongSo()`, `kiemTraCanhBaoTon()` | Item Entity / Catalog Pattern |
| **DanhMuc** | `maDanhMuc`, `tenDanhMuc`, `moTa` | `layDanhMucCon()`, `kiemTraKhongLapVong()` | Reflexive Tree Hierarchy |
| **Kho** | `maKho`, `tenKho`, `diaChi`, `dienThoai`, `loaiKho` | `layDanhSachTonKho()`, `kiemTraTrangThaiKho()` | Place Pattern |
| **ViTriKho** | `maViTri`, `khuVuc`, `dayKe`, `tangKe`, `oKe` | `dinhViToaDo()` | Location Detail |
| **TonKho** | `soLuong`, `soLuongDaGiuCho`, `ngayCapNhat`, `dangKhoaKiemKe` | `layTonKhaDung()`, `tangTon()`, `giamTon()`, `kiemTraXuatAm()` | Association Class |
| **DinhMucTonKho** | `nguongToiThieu`, `nguongToiDa`, `ngayApDung` | `kiemTraViPham()` | Policy / Rule Object |
| **TheKho** | `maGiaoDich`, `ngayGhiSo`, `loaiPhatSinh`, `soLuongBienDong`, `tonLuyKeSauGD` | `ghiNhanBienDong()` | Ledger / Stock Movement |
| **PhongBan** | `maPhongBan`, `tenPhongBan`, `dienThoai`, `diaDiem`, `dinhMucKyHienTai` | `kiemTraHanMucConLai()` | Party Entity |
| **YeuCauCapPhat** | `maYeuCau`, `ngayYeuCau`, `ngayDuyet`, `mucDichSuDung`, `trangThai` | `tinhTongSoLuong()`, `guiYeuCau()`, `pheDuyet()`, `tuChoi()` | Order Pattern (Header) |
| **ChiTietYeuCau** | `maChiTiet`, `soLuongYeuCau`, `soLuongDuyet`, `ghiChu` | `kiemTraSoLuongDuyet()` | Order Pattern (Line Item) |
| **PhieuNhapKho** | `maPhieuNhap`, `ngayNhap`, `lyDoNhap`, `nguonNhap`, `trangThai` | `xacNhanNhapKho()`, `huyPhieu()` | Transaction (Header) |
| **MucNhapKho** | `maMucNhap`, `soLuongGiao`, `soLuongThucNhan`, `viTriKeCungCap` | `tinhSaiLech()` | Line Item |
| **PhieuXuatKho** | `maPhieuXuat`, `ngayXuat`, `lyDoXuat`, `maYeuCauCanCu`, `trangThai` | `kiemTraChongXuatAm()`, `xacNhanXuatVaBanGiao()` | Transaction (Header) |
| **MucXuatKho** | `maMucXuat`, `soLuongYeuCau`, `soLuongThucXuat`, `viTriLayHang` | — | Line Item |
| **BienBanBanGiao** | `maBienBan`, `ngayBanGiao`, `chuKyBenGiao`, `chuKyBenNhan` | `xacNhanBanGiaoHaiBen()` | Handover Document |
| **CanhBaoTonKho** | `maCanhBao`, `thoiDiemPhat`, `tonHienTai`, `nguongMin` | `guiThongBaoThuKho()` | Event / Notification |
| **PhienKiemKe** | `maPhien`, `ngayBatDau`, `phamViKiemKe`, `trangThai` | `chotSoDuSoSach()`, `dongPhienKiemKe()`, `taoPhieuCanBang()` | Audit Transaction |
| **MucKiemKe** | `maMuc`, `soLuongSoSach`, `soLuongThucTe`, `chenhLech` | `tinhChenhLech()` | Audit Line Item |
| **PhieuCanBangKho** | `maPhieuDieuChinh`, `loaiDieuChinh`, `ngayTao`, `lyDo` | `thucHienCanBangTon()` | Balance Adjustment |
| **BaoCaoXNT** | `maBaoCao`, `kyBaoCao`, `tongTonDau`, `tongNhap`, `tongXuat`, `tongTonCuoi` | `xuatBaoCaoExcel()`, `xuatBaoCaoPDF()` | Reporting Aggregate |
| **NhanVien** | `maNV`, `hoTen`, `dienThoai`, `email`, `chucVu`, `trangThai` | `layThongTinChiTiet()` | Party Entity |
| **TaiKhoan** | `tenDangNhap`, `matKhauHash`, `trangThai`, `lanDangNhapCuoi` | `kiemTraMatKhau()`, `doiMatKhau()`, `khoaTaiKhoan()` | Security / Principal |
| **VaiTro** / **Quyen** | `maVaiTro`, `tenVaiTro` / `maQuyen`, `tenQuyen` | — | RBAC Authorization |
| **NhatKyKiemToan** | `maLog`, `thoiDiem`, `hanhDong`, `chiTietThayDoi`, `ipAddress` | — | Security Audit Log |

---

## 4. Các Quy tắc Nghiệp vụ Bất biến (Domain Invariants)

1. **Quy tắc Chống xuất âm kho (BR-01)**: $\text{layTonKhaDung}() = \text{soLuong} - \text{soLuongDaGiuCho} \ge \text{soLuongThucXuat}$. Không cho phép phát lệnh xuất nếu hàng tồn khả dụng không đủ.
2. **Quy tắc Khóa kiểm kê (BR-02)**: Khi kho hoặc mặt hàng đang nằm trong phiên kiểm kê (`dangKhoaKiemKe = TRUE`), toàn bộ giao dịch xuất/nhập/điều chuyển liên quan đều bị đình chỉ.
3. **Quy tắc Căn cứ xuất kho (BR-03)**: Mọi phiếu xuất cấp phát bắt buộc phải có `maYeuCauCanCu` gắn với `YeuCauCapPhat` ở trạng thái `DA_DUYET`.
4. **Quy tắc Hạn mức đơn vị (BR-04)**: Tổng số lượng/giá trị đề nghị cấp phát của phòng ban trong kỳ không được vượt định mức: $\text{chiPhiDaDung} + \text{chiPhiDeXuat} \le \text{dinhMucKyHienTai}$.
5. **Quy tắc Bất biến Thẻ kho (BR-05)**: $\text{tonLuyKeSauGD} = \text{tonTruocGD} + \text{soLuongBienDong}$. Dòng Thẻ kho là bản ghi kế toán bất biến (Append-only).
6. **Quy tắc Cân bằng kiểm kê (BR-06)**: Chênh lệch thừa/thiếu phát sinh sau kiểm kê phải được lập `PhieuCanBangKho` tự động để khớp tồn sổ sách với số đếm thực tế trước khi phê duyệt đóng phiên.

---

## 5. Hình ảnh Rendered và Tài nguyên Liên kết

### Biểu đồ Lớp Lĩnh vực Rendered
![Biểu đồ Lớp Mô hình Lĩnh vực](../diagrams/domain-class-diagram.png)

### File mã nguồn PlantUML
Sơ đồ nguồn hoàn chỉnh: [domain-class-diagram.puml](../plantuml/domain-class-diagram.puml).  
Để render lại sơ đồ ảnh sang thư mục `docs/diagrams/`, chạy script [render-diagrams.bat](../scripts/render-diagrams.bat) (cấu hình `%PLANTUML_JAR%`).

---

## 6. Làm giàu Mô hình Lĩnh vực cho Nền tảng Java 17 / Spring Boot 3 (Enriched Domain Model)

Thực hiện bước chuyển tiếp thiết kế theo giáo trình **IT3120 (`20222-Ch05-ThietKeLop.pdf`, Slides 5–22)** và đồng bộ tuyệt đối với nền tảng triển khai đã chọn (**Java 17 / Spring Boot 3 — JVM OpenJDK 17** + **PostgreSQL 16**, lược đồ **23 bảng 3NF + 02 SQL Views + 10 Indexes** `warehouse_db` tại [schema.sql](../../database/schema.sql), tuyệt đối không có nghiệp vụ mua bán thương mại), mô hình lĩnh vực được làm giàu trên **04 khía cạnh**: chuẩn hóa cú pháp & định kiểu Java 17, định nghĩa giới hạn truy cập/đóng gói, phát hiện & đặc tả đầy đủ bất biến miền (`{invariant}` / OCL), và phân rã vào các gói miền con.

> **Đồng bộ thực thể với CSDL 23 bảng 3NF + 02 Views (`schema.sql`)**: Mô hình lĩnh vực chuẩn gồm **27 lớp thực thể miền** (bao gồm `abstract class PhieuKho` và các lớp cụ thể trong 6 subpackage `quantri`, `danhmuc`, `capphat`, `vanhanhkho`, `kiemkebaocao`, `common`) cùng **08 kiểu liệt kê (`enum`)**. Ở tầng vật lý PostgreSQL 16, lược đồ chuẩn hóa thành **23 bảng 3NF + 02 SQL Views**: gộp `DinhMucTonKho` vào `ton_kho` (`nguong_toi_thieu`, `nguong_toi_da`), gộp `BienBanBanGiao` vào `phieu_xuat_kho` (`ma_bbbg`, `thoi_gian_ky_nhan`, `xac_nhan_hai_ben`), gộp `BanKiemKe` vào `phien_kiem_ke` (`truong_ban_kk`, `thanh_vien_ban_kk`), bổ sung bảng `lich_su_phe_duyet`, ánh xạ `PhieuCanBangKho` qua `ma_phien_kiem_ke` trên `phieu_nhap_kho`/`phieu_xuat_kho`, và hiện thực hóa `CanhBaoTonKho` & `BaoCaoXNT` thành 02 SQL Views (`v_canh_bao_ton_kho`, `v_bao_cao_xnt`).

### 6.1 Bảng Định kiểu Thuộc tính Chuẩn Java 17, Đa bội & Ánh xạ ORM

Mọi kiểu dữ liệu chung chung ở pha phân tích (`DateTime`, `Double`, chuỗi trạng thái thô) đều được chuẩn hóa sang kiểu Java 17 tường minh (`String`, `Long`, `Integer`, `BigDecimal`, `Boolean`, `LocalDate`, `LocalDateTime`, `List<...>`, `Set<...>`, `enum`).

| Gói miền (`com.warehouse.domain.*`) | Lớp / Enum | Bảng PostgreSQL 16 | Thuộc tính định kiểu Java 17, Giá trị mặc định & Đa bội | Ghi chú Ánh xạ ORM đặc thù |
|:---|:---|:---|:---|:---|
| `domain.material` | **`DanhMuc`** | `danh_muc` | `maDanhMuc: String`, `tenDanhMuc: String`, `moTa: String`, `danhMucCha: DanhMuc [0..1]`, `dsDanhMucCon: List<DanhMuc> = ArrayList<> [0..*]`, `dsVatTu: List<VatTu> = ArrayList<> [0..*]`, `ngayTao: LocalDateTime` | Cây phân cấp tự quy chiếu `ma_danh_muc_cha` |
| `domain.material` | **`VatTu`** | `vat_tu` | `maVT: String`, `tenVT: String`, `donViTinh: String`, `quyCach: String`, `hinhAnhURL: String`, `trangThai: TrangThaiVT = DANG_SU_DUNG`, `danhMuc: DanhMuc [0..1]`, `ngayTao: LocalDateTime` | **ORM chuẩn**: `@Table(name = "vat_tu")`, `maVT` $\leftrightarrow$ `ma_vt`, `tenVT` $\leftrightarrow$ `ten_vt` *(đồng bộ [13-database-design.md](./13-database-design.md))* |
| `domain.material` | `TrangThaiVT` *(enum)* | `CHECK` trên `vat_tu.trang_thai` | `DU_THAO`, `DANG_SU_DUNG`, `TAM_KHOA_KIEM_KE`, `NGUNG_SU_DUNG`, `CHO_THANH_LY` | `@Enumerated(EnumType.STRING)` |
| `domain.identity` | **`NhanVien`** | `nhan_vien` | `maNV: String`, `hoTen: String`, `cccd: String`, `ngaySinh: LocalDate`, `gioiTinh: String`, `diaChi: String`, `dienThoai: String`, `email: String`, `chucVu: String`, `phongBan: PhongBan [0..1]`, `trangThai: TrangThaiNhanVien = DANG_LAM_VIEC`, `ngayVaoLam: LocalDateTime`, `taiKhoan: TaiKhoan [0..1]` | `cccd` và `email` mang ràng buộc `UNIQUE` |
| `domain.identity` | **`TaiKhoan`** | `tai_khoan` + `tai_khoan_vai_tro` | `tenDangNhap: String`, `matKhauHash: String`, `nhanVien: NhanVien [1]`, `soLanSai: Integer = 0`, `batBuocDoiMK: Boolean = true`, `trangThai: TrangThaiTaiKhoan = HOAT_DONG`, `lanDangNhapCuoi: LocalDateTime`, `dsVaiTro: Set<VaiTro> = HashSet<> [1..*]` | `@JoinTable(name = "tai_khoan_vai_tro")` ánh xạ N-N với `VaiTro` |
| `domain.identity` | **`VaiTro`** | `vai_tro` + `vai_tro_quyen` | `maVaiTro: String`, `tenVaiTro: String`, `moTa: String`, `dsQuyen: Set<Quyen> = HashSet<> [0..*]` | `@JoinTable(name = "vai_tro_quyen")` ánh xạ N-N với `Quyen` |
| `domain.identity` | **`Quyen`** | `quyen` | `maQuyen: String`, `tenQuyen: String`, `phanHe: String`, `moTa: String` | Quyền RBAC chi tiết theo phân hệ |
| `domain.identity` | **`NhatKyKiemToan`** | `nhat_ky_kiem_toan` | `maLog: Long`, `taiKhoan: TaiKhoan [1]`, `hanhDong: String`, `doiTuong: String`, `diaChiIP: String`, `thoiDiem: LocalDateTime` | `ma_log BIGSERIAL` $\leftrightarrow$ `Long`; thực thể **append-only** |
| `domain.identity` | `TrangThaiTaiKhoan` *(enum)* | `CHECK` trên `tai_khoan.trang_thai` | `HOAT_DONG`, `BI_KHOA`, `NGUNG_HOAT_DONG` | `@Enumerated(EnumType.STRING)` |
| `domain.identity` | **`PhongBan`** | `phong_ban` | `maPhongBan: String`, `tenPhongBan: String`, `dienThoai: String`, `diaDiem: String`, `hanMucKy: BigDecimal = BigDecimal.ZERO`, `trangThai: String = "HOAT_DONG"`, `dsNhanVien: List<NhanVien> [0..*]` | `han_muc_ky NUMERIC(15,2)` $\leftrightarrow$ `BigDecimal` *(không dùng `Double`)* |
| `domain.allocation` | **`YeuCauCapPhat`** | `yeu_cau_cap_phat` | `maYeuCau: String`, `phongBan: PhongBan [1]`, `nvYeuCau: NhanVien [1]`, `ngayYeuCau: LocalDateTime`, `ngayMongMuonNhan: LocalDate`, `mucDichSuDung: String`, `trangThai: TrangThaiYeuCau = CHO_DUYET`, `lyDoTuChoi: String`, `dsChiTiet: List<ChiTietYeuCau> = ArrayList<> [1..*]` | Hợp thành 1..* với `ChiTietYeuCau` (`orphanRemoval = true`) |
| `domain.allocation` | **`ChiTietYeuCau`** | `chi_tiet_yeu_cau` | `id: Long`, `yeuCau: YeuCauCapPhat [1]`, `vatTu: VatTu [1]`, `soLuongYeuCau: Integer`, `soLuongDuyet: Integer = 0`, `ghiChu: String` | `id` dùng `BIGSERIAL` $\leftrightarrow$ `Long` |
| `domain.allocation` | **`LichSuPheDuyet`** | `lich_su_phe_duyet` | `maLichSu: Long`, `yeuCau: YeuCauCapPhat [1]`, `nvDuyet: NhanVien [1]`, `quyetDinh: LoaiQuyetDinh`, `ghiChu: String`, `thoiDiem: LocalDateTime` | Lưu vết lịch sử thẩm định phê duyệt |
| `domain.allocation` | `TrangThaiYeuCau`, `LoaiQuyetDinh` *(enum)* | `CHECK` trên `yeu_cau_cap_phat`, `lich_su_phe_duyet` | `MOI_TAO / CHO_DUYET / DA_DUYET / TU_CHOI / DANG_CAP_PHAT / HOAN_THANH / DA_HUY`; `DUYET_TOAN_PHAN / DUYET_MOT_PHAN / TU_CHOI` | `@Enumerated(EnumType.STRING)` |
| `domain.inventory` | **`Kho`** | `kho` | `maKho: String`, `tenKho: String`, `diaChi: String`, `soDienThoai: String`, `nguoiQuanLy: NhanVien [0..1]`, `dsViTri: List<ViTriKho> [1..*]`, `dsTonKho: List<TonKho> [0..*]` | Hợp thành 1..* với `ViTriKho` |
| `domain.inventory` | **`ViTriKho`** | `vi_tri_kho` | `maViTri: String`, `kho: Kho [1]`, `dayKe: String`, `ke: String`, `tang: String`, `oKe: String` | Tọa độ lưu trữ vật lý 4 cấp (`UNIQUE(ma_kho, day_ke, ke, tang, o_ke)`) |
| `domain.inventory` | **`TonKho`** *(gộp `DinhMucTonKho`)* | `ton_kho` | `kho: Kho [1]`, `vatTu: VatTu [1]`, `soLuongThucTe: Integer = 0`, `soLuongDaGiuCho: Integer = 0`, `nguongToiThieu: Integer = 0`, `nguongToiDa: Integer`, `dangKhoaKiemKe: Boolean = false`, `ngayCapNhat: LocalDateTime` | Lớp liên kết khóa phức hợp `(ma_kho, ma_vt)` |
| `domain.inventory` | **`CanhBaoTonKho`** | `v_canh_bao_ton_kho` *(SQL View)* | `maKho: String`, `maVT: String`, `soLuongThucTe: Integer`, `nguongToiThieu: Integer` | Hiện thực bằng SQL View lọc `so_luong_thuc_te <= nguong_toi_thieu` |
| `domain.inventory` | **`abstract class PhieuKho`** | *(Lớp cha trừu tượng — Chiến lược R8b)* | `# maPhieu: String`, `# kho: Kho [1]`, `# nhanVienLap: NhanVien [1]`, `# ngayLap: LocalDateTime`, `# ghiChu: String`, `# trangThai: String` | `@MappedSuperclass` (Table per Concrete Class `R8b`) |
| `domain.inventory` | **`PhieuNhapKho`** *(extends `PhieuKho`)* | `phieu_nhap_kho` | `maPhieuNhap: String`, `lyDoNhap: LyDoNhap`, `khoNguon: Kho [0..1]`, `phienKiemKe: PhienKiemKe [0..1]`, `dsMucNhap: List<MucNhapKho> = ArrayList<> [1..*]` | Hợp thành 1..* với `MucNhapKho` |
| `domain.inventory` | **`MucNhapKho`** | `muc_nhap_kho` | `id: Long`, `phieuNhap: PhieuNhapKho [1]`, `vatTu: VatTu [1]`, `viTri: ViTriKho [0..1]`, `soLuongGiao: Integer`, `soLuongThucNhan: Integer`, `ghiChu: String` | `@Table(name = "muc_nhap_kho")` |
| `domain.inventory` | **`PhieuXuatKho`** *(gộp `BienBanBanGiao`)* | `phieu_xuat_kho` | `maPhieuXuat: String`, `lyDoXuat: LyDoXuat`, `yeuCauCanCu: YeuCauCapPhat [0..1]`, `phongBanNhan: PhongBan [0..1]`, `khoNhan: Kho [0..1]`, `phienKiemKe: PhienKiemKe [0..1]`, `maBBBG: String`, `thoiGianKyNhan: LocalDateTime`, `xacNhanHaiBen: Boolean`, `dsMucXuat: List<MucXuatKho> = ArrayList<> [1..*]` | Hợp thành 1..* với `MucXuatKho`; gộp `BienBanBanGiao` |
| `domain.inventory` | **`MucXuatKho`** | `muc_xuat_kho` | `id: Long`, `phieuXuat: PhieuXuatKho [1]`, `vatTu: VatTu [1]`, `viTri: ViTriKho [0..1]`, `soLuongDuyet: Integer`, `soLuongThucXuat: Integer`, `ghiChu: String` | `@Table(name = "muc_xuat_kho")` |
| `domain.inventory` | **`TheKho`** | `the_kho` | `maTheKho: Long`, `kho: Kho [1]`, `vatTu: VatTu [1]`, `loaiGiaoDich: String`, `soLuongPhatSinh: Integer`, `tonSauGiaoDich: Integer`, `maChungTu: String`, `thoiDiem: LocalDateTime` | Sổ cái **append-only** (không sửa/xóa) |
| `domain.inventory` | **`PhienKiemKe`** *(gộp `BanKiemKe`)* | `phien_kiem_ke` | `maPhien: String`, `kho: Kho [1]`, `truongBanKK: NhanVien [1]`, `thanhVienBanKK: String`, `ngayBatDau: LocalDateTime`, `ngayHoanTat: LocalDateTime`, `phamVi: String`, `trangThai: TrangThaiKiemKe = MOI_TAO`, `dsMucKiemKe: List<MucKiemKe> = ArrayList<> [1..*]` | Hợp thành 1..* với `MucKiemKe`; gộp `BanKiemKe` |
| `domain.inventory` | **`MucKiemKe`** | `muc_kiem_ke` | `id: Long`, `phienKiemKe: PhienKiemKe [1]`, `vatTu: VatTu [1]`, `soLuongSoSach: Integer`, `soLuongThucTe: Integer`, `/chenhLech: Integer`, `lyDoChenhLech: String` | `chenh_lech INT GENERATED ALWAYS AS (so_luong_thuc_te - so_luong_so_sach) STORED` |
| `domain.inventory` | `LyDoNhap`, `LyDoXuat`, `TrangThaiKiemKe`, `LoaiChenhLech` *(enum)* | `CHECK` trên các bảng kho | Đầy đủ giá trị enum khớp 100% ràng buộc `CHECK` trong `database/schema.sql` | `@Enumerated(EnumType.STRING)` |

---

### 6.2 Giới hạn Truy cập (Access Modifiers) & Quy tắc Đóng gói Bất biến

Tuân thủ ký hiệu UML 2.5 chuẩn (`-` `private`, `#` `protected`, `+` `public`, `~` `package-private`) và ràng buộc `{readOnly}` / `final`:

| Mức độ Truy cập / Ràng buộc | Ký hiệu UML | Phạm vi áp dụng trong Mô hình Lĩnh vực | Lý do Thiết kế & An toàn Dữ liệu |
|:---|:---:|:---|:---|
| **`private`** | `-` | **100% thuộc tính trạng thái** của 22 lớp thực thể cụ thể (`soLuong`, `matKhauHash`, `trangThai`, `dinhMucKy`, `dsChiTiet`...). | Bảo vệ tính đóng gói (Encapsulation), ngăn sửa trạng thái trực tiếp từ ngoài lớp gây vi phạm bất biến. |
| **`protected`** | `#` | Các thành phần dùng chung cho kế thừa trong `abstract class PhieuKho` (`# maPhieu`, `# kho`, `# nhanVienLap`, `# ngayLap`, `# ghiChu`, `# trangThai`, `# kiemTraKhoKhongBiKhoa()`, `# kiemTraCoTheSua()`). | Cho phép `PhieuNhapKho` và `PhieuXuatKho` tái sử dụng trực tiếp mà không phơi bày ra ngoài gói. |
| **`public`** | `+` | Các phương thức hành vi nghiệp vụ (`+ tang()`, `+ giam()`, `+ duyet()`, `+ tuChoi()`, `+ xacNhan()`, `+ tinhChenhLech()`, `+ /layTonKhaDung()`). | Hình thành giao diện miền rõ ràng để tầng Service tương tác theo hợp đồng. |
| **`package-private`** | `~` | Các hàm hỗ trợ nội bộ gói miền (`~ capNhatThongTin()`, `~ ganDanhMuc()`, `~ ghiNhanDangNhap()`, `~ ganGhiChu()`, `~ ngungCongTac()`, `~ /tinhTongSoLuongYeuCau()`). | Giới hạn thao tác phụ trợ chỉ cho các lớp/hợp thành cùng gói miền gọi lẫn nhau. |
| **Bất biến Định danh (`{readOnly}` / `final`)** | `{readOnly}` | Khóa chính định danh (`maVT`, `maKho`, `maPhieu`, `maYeuCau`, `maNV`, `tenDangNhap`, `maDanhMuc`, `maVaiTro`, `maQuyen`, `maBienBan`, `maCanhBao`, `maPhien`, `id`) và dấu thời gian khởi tạo (`ngayTao`, `ngayLap`, `ngayYeuCau`, `ngayBatDau`, `ngayBanGiao`). | Khởi tạo một lần qua constructor, **không cung cấp setter** thay đổi khóa chính hay thời điểm tạo chứng từ. |
| **Bất biến Sổ cái (`append-only`)** | `<<append-only>>` | Hai lớp **`TheKho`** và **`NhatKyKiemToan`**: toàn bộ thuộc tính đều `- {final} ... {readOnly}`, chỉ tạo mới qua factory tĩnh (`taoLog()`, `forImport()`, `forExport()`, `forAuditAdjust()`). | Không tồn tại setter, `update()` hay `delete()`; đảm bảo tính bất khả xâm phạm của lịch sử kho và nhật ký kiểm toán (`BR08`, `DI-05`). |
| **Đóng gói Tồn kho & Mật khẩu** | `-` + phương thức miền | `TonKho` **không có** `setSoLuong()` hay `setSoLuongDaGiuCho()`; chỉ thay đổi qua `tang(sl)`, `giam(sl)`, `giuCho(sl)`, `giaiPhongGiuCho(sl)`, `dieuChinhKiemKe(slThucTe)`. `TaiKhoan` **không có** getter công khai trả `matKhauHash`. | Buộc mọi biến động tồn kho đi qua kiểm tra chống xuất âm & khóa kiểm kê; chống rò rỉ chuỗi băm BCrypt (`BR01`). |

---

### 6.3 Danh mục Đầy đủ Các Bất biến Lĩnh vực Phát hiện được (Domain Invariants)

Ngoài 06 bất biến OCL tổng quát (`DI-01`..`DI-06`) trong [21-message-contracts-and-methods.md](./21-message-contracts-and-methods.md), quá trình làm giàu mô hình đối chiếu với `database/schema.sql` phát hiện và ghi nhận đầy đủ **19 bất biến miền** chia theo 2 nhóm:

#### A. Nhóm Bất biến Giá trị (Value & Derived Invariants)
| Mã | Lớp chịu ràng buộc | Biểu thức Bất biến (`{invariant}` / OCL) | Nguồn kiểm chứng (`schema.sql` / BR) |
|:---:|:---|:---|:---|
| **`INV-V01`** | `VatTu` | `self.tenVT <> null and self.tenVT.trim().size() > 0` | `vat_tu.ten_vt NOT NULL`, `BR04` |
| **`INV-V02`** | `PhongBan` | `self.hanMucKy >= 0` *(kiểu `BigDecimal`, đơn vị quy chuẩn định mức kỳ)* | `phong_ban.han_muc_ky NUMERIC(15,2) CHECK (>= 0)`, `BR35` |
| **`INV-V03`** | `ChiTietYeuCau` | `self.soLuongYeuCau > 0` và `0 <= self.soLuongDuyet <= self.soLuongYeuCau` | `chi_tiet_yeu_cau` `CHECK` & `INV-02`, `BR34`, `BR38` |
| **`INV-V04`** | `TonKho` | `self.soLuongThucTe >= 0` và `0 <= self.soLuongDaGiuCho <= self.soLuongThucTe` | `ton_kho` `CHECK`, `INV-05`, `BR21` |
| **`INV-V05`** | `TonKho` *(Suy diễn)* | `self.layTonKhaDung() = self.soLuongThucTe - self.soLuongDaGiuCho >= 0` | Thuộc tính suy diễn `/layTonKhaDung()`, `INV-05` |
| **`INV-V06`** | `MucNhapKho` | `self.soLuongGiao > 0` và `self.soLuongThucNhan > 0` | `muc_nhap_kho` `CHECK (> 0)`, `BR15` |
| **`INV-V07`** | `MucXuatKho` | `self.soLuongDuyet >= 0` và `0 < self.soLuongThucXuat <= self.soLuongDuyet` *(hoặc theo xuất nội bộ)* | `muc_xuat_kho` `CHECK`, `BR38` |
| **`INV-V08`** | `TheKho` | `self.soLuongPhatSinh <> 0` và `self.tonSauGiaoDich >= 0` | `the_kho` `CHECK`, `INV-07` |
| **`INV-V09`** | `MucKiemKe` | `self.soLuongSoSach >= 0`, `self.soLuongThucTe >= 0`, và `self.chenhLech = self.soLuongThucTe - self.soLuongSoSach` | `muc_kiem_ke.chenh_lech GENERATED ALWAYS AS ... STORED`, `INV-06` |
| **`INV-V10`** | `DinhMucTonKho` (`TonKho`) | `0 <= self.nguongToiThieu < self.nguongToiDa` | `ton_kho` `CHECK`, `INV-04`, `BR06` (cảnh báo qua View `v_canh_bao_ton_kho`) |

#### B. Nhóm Bất biến Logic, Trạng thái & Loại trừ XOR (Logic, State & XOR Invariants)
| Mã | Lớp chịu ràng buộc | Biểu thức Bất biến (`{invariant}` / OCL) | Nguồn kiểm chứng / Ý nghĩa nghiệp vụ |
|:---:|:---|:---|:---|
| **`INV-L01`** | `PhieuXuatKho` *(XOR)* | - Nếu `lyDoXuat == CAP_PHAT_PHONG_BAN`: bắt buộc `phongBanNhan <> null`, `khoNhan == null`, và `yeuCauCanCu <> null && yeuCauCanCu.trangThai == DA_DUYET`.<br>- Nếu `lyDoXuat == CHUYEN_KHO_DI` *(điều chuyển nội bộ xuất đi)*: bắt buộc `khoNhan <> null && !khoNhan.equals(kho)` và `phongBanNhan == null`. | Bảo đảm phân biệt rạch ròi xuất cấp phát đơn vị vs điều chuyển liên kho (`BR22`, `DI-03`). |
| **`INV-L02`** | `PhieuNhapKho` *(XOR)* | - Nếu `lyDoNhap == CHUYEN_KHO_DEN` *(điều chuyển nội bộ nhập về)*: bắt buộc `khoNguon <> null && !khoNguon.equals(kho)`.<br>- Nếu `lyDoNhap == HOAN_NHAP_PHONG_BAN`: bắt buộc `phongBanGiao <> null`. | Chặn tự điều chuyển từ kho về chính nó; truy vết nguồn nhập (`BR25`). |
| **`INV-L03`** | `TheKho` *(XOR & Append-only)* | `(self.phieuNhap <> null and self.phieuXuat == null) or (self.phieuNhap == null and self.phieuXuat <> null)`; không hỗ trợ sửa/xóa sau khi ghi. | `chk_thekho_chungtu_xor` trong `schema.sql`, `DI-05`. |
| **`INV-L04`** | `YeuCauCapPhat` | - `dsChiTiet->size() >= 1`.<br>- `trangThai in {MOI_TAO, CHO_DUYET}` $\Rightarrow$ `ngayDuyet == null`.<br>- `trangThai in {DA_DUYET, TU_CHOI}` $\Rightarrow$ `ngayDuyet <> null && ngayDuyet >= ngayYeuCau`.<br>- `trangThai == TU_CHOI` $\Rightarrow$ `lyDoTuChoi <> null && !lyDoTuChoi.isBlank()`. | Toàn vẹn vòng đời phê duyệt (`BR33`, `BR37`, `DI-03`). |
| **`INV-L05`** | `TonKho` *(Khóa kiểm kê)* | Khi `self.dangKhoaKiemKe == true`: cấm mọi thao tác nhập/xuất/giữ chỗ thường (`tang()`, `giam()`, `giuCho()` ném `InventoryLockedException`); chỉ mở thay đổi qua `dieuChinhKiemKe()`. | Bảo toàn số dư đóng băng khi kiểm kê (`BR23`, `BR27`, `DI-02`). |
| **`INV-L06`** | `PhieuKho` *(Bất biến chứng từ)* | Khi `self.trangThai == TrangThaiPhieu.DA_XAC_NHAN`: chứng từ trở thành **bất biến (immutable)**, không cho phép sửa dòng hàng hay chuyển ngược về `MOI_TAO`. | Chống sửa chứng từ đã hạch toán vào `TonKho` & `TheKho` (`BR17`). |
| **`INV-L07`** | `MucKiemKe` | `self.chenhLech <> 0` $\Rightarrow$ `self.lyDoChenhLech <> null && !self.lyDoChenhLech.isBlank()` | Bắt buộc giải trình sai lệch trước khi cân bằng kho (`BR28`, `DI-06`). |
| **`INV-L08`** | `DanhMuc` | `self.danhMucCha == null or !self.danhMucCha.equals(self)` và đồ thị cha-con không chứa chu trình (DAG). | Chống lặp vòng cây danh mục vô hạn (`BR11`). |
| **`INV-L09`** | `TaiKhoan` & `NhanVien` | `TaiKhoan.dsVaiTro->size() >= 1` (`BR02`); `NhanVien.email` và `NhanVien.cccd` duy nhất toàn hệ thống (`BR39`). | Bảo mật RBAC đặc quyền tối thiểu và định danh nhân sự duy nhất. |

---

### 6.4 Biểu đồ Mô hình Lĩnh vực Làm giàu (Rendered)

![Mô hình Lĩnh vực Làm giàu cho Java 17 / Spring Boot 3](../diagrams/enriched-domain-model.png)

- Mã nguồn PlantUML: [enriched-domain-model.puml](../plantuml/enriched-domain-model.puml)
- Render bằng script: [render-diagrams.bat](../scripts/render-diagrams.bat) (cấu hình `%PLANTUML_JAR%`).
