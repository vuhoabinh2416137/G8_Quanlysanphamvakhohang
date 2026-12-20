# 22 - Sơ đồ Thành phần Hệ thống (Component Diagram — UML 2.x)

> **Học phần**: IT3120 - Phân tích và Thiết kế Hệ thống Thông tin — Đại học Bách Khoa Hà Nội (HUST)  
> **Đề tài**: Hệ thống Quản lý Vật tư và Kho hàng Nội bộ Tổ chức (Internal WMS — Nhóm 8)  
> **Tài liệu chuẩn tham chiếu**: `20222-KienTrucHeThong.pdf` (Slides 48–55)  
> **Phạm vi nghiệp vụ**: Đóng gói mô-đun hóa **07 Ca sử dụng cốt lõi (`UC01`–`UC07`)** (không tính Đăng nhập/Đăng xuất, không có nghiệp vụ mua bán thương mại).

---

## 1. Mục tiêu và Ký hiệu Chuẩn UML 2.x (IT3120 Slides 48–55)

Theo giáo trình **IT3120 - Kiến trúc Hệ thống (Slides 48–55)**, **Sơ đồ thành phần (Component Diagram)** biểu diễn kiến trúc mô-đun vật lý/logic của hệ thống thông qua các khối đóng gói độc lập và hợp đồng giao tiếp rõ ràng:

- **Ký hiệu thành phần (`«component»`)**: Hình chữ nhật kèm biểu tượng hai thanh lồng bên góc phải (`componentStyle uml2`), tổ chức theo 3 nhóm khuôn mẫu đúng chuẩn **Slide 55** và ánh xạ trực tiếp sang **kiến trúc phân tầng phần mềm 5 tầng (`HCI`, `PD`, `DM`, `PA`, `Foundation`)** của Sơ đồ Gói ([10-package-diagram.md](./10-package-diagram.md)):
  1. `«giao diện»`: Các thành phần trình diễn phía máy khách (`Web SPA Portal`, `PDA Barcode Client`) — thuộc tầng **`HCI`** *(cùng các `REST Controllers` đóng gói trong `warehouse-app.jar`)*.
  2. `«component»`: 05 thành phần nghiệp vụ cốt lõi bao phủ trọn vẹn `UC01`–`UC07` — thuộc tầng **`PD`** (*Problem Domain*).
  3. `«hạ tầng»`: Các thành phần dịch vụ kỹ thuật dùng chung và lưu trữ cố định — phân bổ vào tầng **`PA`** (`BaoMatJWT`, `ThongBaoEmail`) và tầng **`DM`** (`LuuTruCoDinhDAM`, `CSDLKhoHang`); các lớp ngoại lệ và tiện ích dùng chung thuộc tầng **`Foundation`** được đóng gói dùng chung trong `warehouse-app.jar`.
- **Phân biệt với 4 tầng thực thi runtime**: Kiến trúc thiết kế của hệ thống chuẩn hóa **5 tầng kiến trúc gói (`HCI`, `PD`, `DM`, `PA`, `Foundation`)** ở cấp cấu trúc gói/thành phần; còn khi mô tả luồng gọi tuần tự trên các lifeline runtime (Sequence Diagrams & Real Use Cases) sử dụng **4 tầng thực thi runtime (`Boundary/UI` $\rightarrow$ `Controller` $\rightarrow$ `Service` $\rightarrow$ `DAM/DB`)**.
- **Giao diện cung cấp (Provided Interface — ký hiệu cây kẹo mút `o-`)**: Mô tả tập dịch vụ mà thành phần xuất ra cho bên ngoài sử dụng.
- **Giao diện yêu cầu (Required Interface — mũi tên phụ thuộc `..> «use»` tới giao diện cung cấp)**: Mô tả các giao diện mà thành phần đòi hỏi từ thành phần khác để hoàn thành chức năng, đảm bảo nguyên lý thay thế độc lập (Pluggability) và đảo ngược phụ thuộc (DIP).

---

## 2. Đặc tả Chi tiết Các Thành phần & Giao diện

### 2.1 Tầng Giao diện (`«giao diện»`)

| Thành phần | Môi trường chạy | Giao diện yêu cầu (Required) | Chức năng chính |
|:--|:--|:--|:--|
| **`Web SPA Portal`** | Trình duyệt Web (PC / Laptop) | `IAuthRBAC`, `IVatTuCatalog`, `ICapPhatFlow`, `ITonKhoACID`, `IKiemKeReport` | Giao diện quản trị Dashboard, cấu hình RBAC, quản lý danh mục vật tư, lập/duyệt cấp phát, lập phiếu nhập/xuất/điều chuyển, kiểm kê và xuất báo cáo X-N-T. |
| **`PDA Barcode Client`** | Mobile Web Browser (Thiết bị PDA Kho) | `IAuthRBAC`, `IVatTuCatalog`, `ITonKhoACID`, `IKiemKeReport` | Giao diện di động tối ưu quét mã vạch/QR tại kệ kho phục vụ tiếp nhận nhập kho, soạn hàng xuất kho và kiểm đếm thực tế tại chỗ. |

### 2.2 Tầng Nghiệp vụ Cốt lõi (`«component»` — Phủ kín `UC01`–`UC07`)

| Thành phần (`«component»`) | UC & Chủ trì (Owner) | Giao diện cung cấp (`o-`) | Giao diện yêu cầu (`«use»`) | Hợp đồng nghiệp vụ cốt lõi |
|:--|:--|:--|:--|:--|
| **`QuanTriRBAC`** | **`UC01`** — Vũ Hòa Bình (TV1) | **`IAuthRBAC`** | `ISecurityAuth`, `IDataAccess` | Quản lý hồ sơ nhân viên, cơ cấu phòng ban, cấp/khóa tài khoản, ma trận 4 vai trò RBAC (`ROLE_ADMIN`, `ROLE_WAREHOUSE_MGR`, `ROLE_DEPT_STAFF`, `ROLE_WAREHOUSE_STAFF`) và ghi `nhat_ky_kiem_toan`. |
| **`DanhMucVatTu`** | **`UC02`** — Nguyễn Trung Ngân (TV4) | **`IVatTuCatalog`** | `IDataAccess` | Quản lý cây danh mục đệ quy không vòng lặp (`BR11`), hồ sơ thông số kỹ thuật vật tư/thiết bị (`vat_tu`), ngưỡng tồn tối thiểu/tối đa (`0 <= nguong_toi_thieu < nguong_toi_da` trên `ton_kho`) và trạng thái lưu hành. |
| **`YeuCauCapPhat`** | **`UC03`** — Lý Công Hiếu (TV2)<br>**`UC04`** — Phạm Duy Hiếu (TV3) | **`ICapPhatFlow`** | `IVatTuCatalog`, `IDataAccess`, `INotification` | Lập phiếu đề nghị cấp phát nội bộ (`UC03`), kiểm tra hạn mức kỳ của phòng ban (`BR35`), thẩm định tồn khả dụng và ra quyết định duyệt toàn phần/một phần/từ chối (`UC04`), lưu `lich_su_phe_duyet` và gửi thông báo email qua SMTP. |
| **`DieuPhoiKhoVan`** | **`UC05`** — Hoàng Trọng Đức Anh (TV5)<br>**`UC06`** — Đỗ Duy Đức (TV6) | **`ITonKhoACID`** | `ICapPhatFlow`, `IDataAccess`, `INotification` | Nhập kho (phân bổ, hoàn nhập phòng ban, chuyển kho đến), xuất kho cấp phát/chuyển kho đi (`UC05`, `UC06`), khóa hàng kiểm tra chống xuất âm (`BR21`), ghi nhận thông tin bàn giao trên `phieu_xuat_kho` (`ma_bbbg`, `xac_nhan_hai_ben`), ghi sổ cái thẻ kho (`the_kho`) và truy vấn cảnh báo tồn thấp qua View `v_canh_bao_ton_kho`. |
| **`KiemKeBaoCao`** | **`UC07`** — Hồ Hà An Nam (TV7) | **`IKiemKeReport`** | `ITonKhoACID`, `IDataAccess` | Mở phiên kiểm kê, khóa giao dịch kho tạm thời (`BR27`), chốt tồn sổ sách, đối soát chênh lệch thực tế, tự động sinh phiếu nhập/xuất cân bằng kho và tổng hợp báo cáo Xuất–Nhập–Tồn (X-N-T), cấp phát theo phòng ban. |

### 2.3 Tầng Hạ tầng & Lưu trữ (`«hạ tầng»`)

| Thành phần (`«hạ tầng»`) | Giao diện cung cấp (`o-`) | Giao diện yêu cầu | Trách nhiệm kỹ thuật |
|:--|:--|:--|:--|
| **`BaoMatJWT`** | **`ISecurityAuth`** | — | Sinh/xác thực JWT (`HS256`, Stateless), băm mật khẩu BCrypt (cost 10–12), kiểm tra quyền RBAC tại tầng API Filter. |
| **`LuuTruCoDinhDAM`** | **`IDataAccess`** | `JDBC_SQL` | Đóng gói các lớp `AbstractDAM` / DAM cho 23 bảng 3NF + 02 Views, quản lý Connection Pool (`HikariCP`, max 50 connections) và điều phối Transaction ACID (`READ_COMMITTED` + `SELECT ... FOR UPDATE`). |
| **`ThongBaoEmail`** | **`INotification`** | — | Kết nối máy chủ SMTP qua `STARTTLS (Port 587)` gửi email kết quả thẩm định cấp phát và cảnh báo vật tư chạm ngưỡng tối thiểu. |
| **`CSDLKhoHang`** | **`JDBC_SQL`** | — | Hệ quản trị CSDL quan hệ **PostgreSQL 16 RDBMS** lưu trữ schema `warehouse_db` gồm **23 bảng chuẩn hóa 3NF + 02 SQL Views + 10 Indexes** (Port 5432). |

---

## 3. Đặc tả Giao diện (Interface Contracts Summary)

| Giao diện | Thành phần cung cấp | Các phương thức đặc trưng (khớp [21-message-contracts-and-methods.md](./21-message-contracts-and-methods.md)) |
|:--|:--|:--|
| **`IAuthRBAC`** | `QuanTriRBAC` | `capTaiKhoanMoi()`, `ganVaiTroRBAC()`, `khoaTaiKhoan()`, `traCuuAuditLog()` |
| **`IVatTuCatalog`** | `DanhMucVatTu` | `taoDanhMuc()`, `themVatTuMoi()`, `capNhatNguongTon()`, `timKiemVatTu()` |
| **`ICapPhatFlow`** | `YeuCauCapPhat` | `taoYeuCauCapPhat()`, `guiYeuCauDuyet()`, `pheDuyetYeuCau()`, `tuChoiYeuCau()` |
| **`ITonKhoACID`** | `DieuPhoiKhoVan` | `taoPhieuNhapKho()`, `dieuChuyenKho()`, `taoPhieuXuatKho()`, `kyBienBanBanGiao()`, `kiemTraTonKhaDung()` |
| **`IKiemKeReport`** | `KiemKeBaoCao` | `khoiTaoPhienKiemKe()`, `ghiNhanKiemDem()`, `pheDuyetCanBangKho()`, `xuatBaoCaoXNT()` |
| **`IDataAccess`** | `LuuTruCoDinhDAM` | `executeInTransaction()`, `acquireRowLock()`, `getAll()`, `getById()`, `add()`, `update()` |
| **`ISecurityAuth`** | `BaoMatJWT` | `issueJwtToken()`, `verifyJwtToken()`, `hashPassword()`, `verifyPermission()` |
| **`INotification`** | `ThongBaoEmail` | `sendAllocationDecisionEmail()`, `sendLowStockAlertEmail()` |
| **`JDBC_SQL`** | `CSDLKhoHang` | Giao thức PostgreSQL Wire Protocol / JDBC Driver (`jdbc:postgresql://db-host:5432/warehouse_db`) |

---

## 4. Ánh xạ Component $\longleftrightarrow$ Artifact (`«manifest»`) & Node (`«deploy»`)

Theo chuẩn UML 2.5 (**IT3120 Slides 60–62**), mỗi thành phần logic được đóng gói vật lý thành thành phẩm (`«artifact»`) thông qua quan hệ **`«manifest»`** và triển khai lên nút phần cứng tương ứng qua **`«deploy»`** (xem sơ đồ tại [11-deployment-diagram.md](./11-deployment-diagram.md) và [deployment-manifest-scale.puml](../plantuml/deployment-manifest-scale.puml)):

| Thành phần (`Component`) | Thành phẩm (`«artifact»`) | Quan hệ `«manifest»` | Nút triển khai (`«device»` / `«execution environment»`) |
|:--|:--|:--|:--|
| `Web SPA Portal` | `warehouse-spa.zip` | `warehouse-spa.zip ..> Web SPA Portal` | Máy trạm người dùng (PC / Laptop) / Trình duyệt Web *(phục vụ tĩnh qua Nginx)* |
| `PDA Barcode Client` | `pda-scanner.pwa` | `pda-scanner.pwa ..> PDA Barcode Client` | Thiết bị cầm tay PDA Quét mã / Mobile Web Browser |
| `QuanTriRBAC`, `DanhMucVatTu`, `YeuCauCapPhat`, `DieuPhoiKhoVan`, `KiemKeBaoCao`, `BaoMatJWT`, `LuuTruCoDinhDAM`, `ThongBaoEmail` | `warehouse-app.jar` | `warehouse-app.jar ..> <8 Components>` | Application Server (Linux) / `JVM OpenJDK 17 / Spring Boot` *(AppConfig: thread-pool, ACID, port 8080, maxConnections 50)* |
| `CSDLKhoHang` | [database/schema.sql](../../database/schema.sql) | `database/schema.sql ..> CSDLKhoHang` | Database Server (Linux) / `PostgreSQL 16 RDBMS` (`warehouse_db` — 23 bảng 3NF + 02 Views + 10 Indexes) |

---

## 5. Sơ đồ Thành phần Hệ thống Rendered (UML 2.x)

![Sơ đồ Thành phần Hệ thống](../diagrams/component-diagram.png)

### File nguồn PlantUML & Lệnh Render
- Mã nguồn PlantUML: [component-diagram.puml](../plantuml/component-diagram.puml)
- Render bằng script: [render-diagrams.bat](../scripts/render-diagrams.bat) (cấu hình `%PLANTUML_JAR%`).
