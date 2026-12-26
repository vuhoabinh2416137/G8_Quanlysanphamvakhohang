# Backend Blueprint — G8 Internal WMS

> **Trạng thái:** Đã hoàn thiện mã nguồn Backend (Spring Boot 3.3.5 / Java 17), đầy đủ 7 phân hệ UC01–UC07, 41 BRs, 7 INVs, và bộ kiểm thử tự động JUnit 5 / MockMvc.  
> **Tài liệu tham chiếu:** [../docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md) · [../database/schema.sql](../database/schema.sql)

---

## 1. Ngăn xếp Công nghệ Mục tiêu

- **Ngôn ngữ & Framework:** Java 17, Spring Boot 3.x (Spring Web, Spring Security, Spring Data JDBC / JPA, Spring Mail, Validation)
- **CSDL:** PostgreSQL 16 (Port `5432`)
- **Xác thực & Bảo mật:** JWT Stateless + BCrypt Password Hashing + RBAC 4 vai trò (`ROLE_ADMIN`, `ROLE_WAREHOUSE_MGR`, `ROLE_DEPT_STAFF`, `ROLE_WAREHOUSE_STAFF`)

---

## 2. Kiến trúc 5 Tầng & Cấu trúc Gói (Packages)

```text
src/main/java/vn/edu/hust/g8/wms/
├── hci/
│   └── controller/            # REST Controllers ánh xạ UC01..UC07 & Message Contracts
├── pd/                        # Problem Domain (27 Entity/Service Classes + 08 Enums)
│   ├── quantri/               # UC01: PhongBan, NhanVien, TaiKhoan, VaiTro, Quyen, NhatKyKiemToan
│   ├── danhmuc/               # UC02: DanhMuc, VatTu, Kho, ViTriKho, TonKho, TheKho
│   ├── capphat/               # UC03 & UC04: YeuCauCapPhat, ChiTietYeuCau, LichSuPheDuyet
│   ├── vanhanhkho/            # UC05 & UC06: PhieuNhapKho, MucNhapKho, PhieuXuatKho, MucXuatKho
│   ├── kiemkebaocao/          # UC07: PhienKiemKe, MucKiemKe, BaoCaoXNT
│   └── common/                # Patterns, Base Entities & Domain Exceptions
├── dm/
│   └── dam/                   # Data Management: AbstractDAM<T, ID> & các DAM cụ thể cho 23 bảng
├── pa/                        # Physical Architecture
│   ├── security/              # JWT Filter, UserDetailsService, RBAC Guards
│   ├── mail/                  # SMTP TLS (:587) Notification Service
│   └── config/                # DataSource, OpenAPI/Swagger, CORS, Jackson
└── foundation/                # Tiện ích dùng chung: IdGenerator (YC-/PNK-/PXK-/BBBG-/PKK-/PCB-/LOG-), AuditHelper
```

---

## 3. Quy mô Mô hình Miền & Design Patterns

- **27 lớp miền (Problem Domain)** phân bổ trên 6 subpackage: `quantri`, `danhmuc`, `capphat`, `vanhanhkho`, `kiemkebaocao`, `common`.
- **08 Enums chuẩn hóa trạng thái:** đồng bộ 1-1 với ràng buộc `CHECK` trong [../database/schema.sql](../database/schema.sql).
- **Tầng truy xuất dữ liệu (`dm/dam`):** sử dụng lớp trừu tượng `AbstractDAM<T, ID>` để thống nhất thao tác CRUD, giao dịch và ánh xạ bản ghi.
- **02 GoF Design Patterns cốt lõi:**
  1. **Factory Method (`PhieuKhoFactory`):** khởi tạo thống nhất các chứng từ kho nội bộ (`PhieuNhapKho` với `PNK-YYYYMMDD-XXX`, `PhieuXuatKho` với `PXK-YYYYMMDD-XXX` / `BBBG-YYYYMMDD-XXX`, `PCB-YYYYMMDD-XXX`).
  2. **Observer (`TonKhoSubject`, `LowStockAlertObserver`, `AuditLogObserver`):** tự động phát cảnh báo khi `so_luong_thuc_te <= nguong_toi_thieu` (`v_canh_bao_ton_kho`) và ghi `nhat_ky_kiem_toan` mỗi khi tồn kho hoặc quyền hạn thay đổi.

---

## 4. Bước tiếp theo khi bắt đầu Coding

1. Tạo `backend/pom.xml` với Java 17 và Spring Boot 3.x starters (`web`, `security`, `jdbc`/`jpa`, `mail`, `validation`, `postgresql`).
2. Cấu hình `application.yml` kết nối PostgreSQL 16 tại `localhost:5432` và thiết lập biến môi trường JWT/SMTP.
3. Cài đặt `foundation` + `AbstractDAM<T, ID>` trước, sau đó triển khai lần lượt `UC01` → `UC07`.
