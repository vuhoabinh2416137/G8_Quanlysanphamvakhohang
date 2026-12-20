# 20 - Đặc tả Ca sử dụng Thực tế (Real Use Cases — Mức Thiết kế Đầy đủ 07 UC)

> **Học phần**: IT3120 - Phân tích và Thiết kế Hệ thống Thông tin — Đại học Bách Khoa Hà Nội (HUST)  
> **Cơ sở phương pháp**: `20222-ChuyenSangThietKe.pdf` (Slide 5), `20222-KienTrucHeThong.pdf` (Slide 39), mẫu `ca-su-dung-dac-ta.odt` ánh xạ sang **Mức Thiết kế chi tiết (Design Level)**  
> **Quy chuẩn đề tài**: **Không tính Đăng nhập/Đăng xuất**; bao phủ trọn vẹn **07 Ca sử dụng nghiệp vụ cốt lõi (`UC01`–`UC07`)**; tuyệt đối không có nghiệp vụ mua bán thương mại.

---

## Bảng Tổng hợp Ánh xạ Thiết kế 07 Ca sử dụng Thực tế

| Mã UC | Tên Ca sử dụng Thực tế | Chủ trì (Owner) | Màn hình UI (`<<view>>`) | REST API Endpoint chính | Controller $\rightarrow$ Service $\rightarrow$ DAM/DAO | Bảng PostgreSQL 16 chịu tác động |
|:---:|:---|:---|:---|:---|:---|:---|
| **UC01** | Quản trị Người dùng & Phân quyền RBAC | **Vũ Hòa Bình** *(TV1)* | `UserRBACView` (`/admin/users-rbac`) | `POST /api/v1/admin/users-rbac`<br>`PUT /api/v1/admin/users/{user}/roles` | `AuthController` $\rightarrow$ `AuthServiceImpl` $\rightarrow$ `AuthDAM` | `nhan_vien`, `tai_khoan`, `vai_tro`, `tai_khoan_vai_tro`, `quyen`, `vai_tro_quyen`, `nhat_ky_kiem_toan` |
| **UC02** | Quản lý Danh mục & Hồ sơ Vật tư, Thiết bị | **Nguyễn Trung Ngân** *(TV4)* | `VatTuCatalogView` (`/catalog/items`) | `PUT /api/v1/catalog/categories/{maDM}`<br>`POST /api/v1/catalog/items` | `VatTuController` $\rightarrow$ `VatTuServiceImpl` $\rightarrow$ `VatTuDAM` | `danh_muc`, `vat_tu`, `vi_tri_kho`, `ton_kho`, `nhat_ky_kiem_toan` |
| **UC03** | Lập & Theo dõi Yêu cầu Cấp phát Vật tư | **Lý Công Hiếu** *(TV2)* | `YeuCauCapPhatView` (`/allocations/requests`) | `POST /api/v1/allocations/requests`<br>`DELETE /api/v1/allocations/requests/{maYC}` | `YeuCauCapPhatController` $\rightarrow$ `YeuCauCapPhatServiceImpl` $\rightarrow$ `YeuCauCapPhatDAM` | `yeu_cau_cap_phat`, `chi_tiet_yeu_cau`, `phong_ban`, `nhat_ky_kiem_toan` |
| **UC04** | Thẩm định & Phê duyệt Yêu cầu Cấp phát | **Phạm Duy Hiếu** *(TV3)* | `PheDuyetYeuCauView` (`/allocations/approvals`) | `PUT /api/v1/allocations/requests/{maYC}/decision` | `YeuCauCapPhatController` $\rightarrow$ `YeuCauCapPhatServiceImpl` $\rightarrow$ `TonKhoServiceImpl` $\rightarrow$ `YeuCauCapPhatDAM`, `LichSuPheDuyetDAM`, `TonKhoDAM` | `yeu_cau_cap_phat`, `chi_tiet_yeu_cau`, `lich_su_phe_duyet`, `ton_kho`, `nhat_ky_kiem_toan` |
| **UC05** | Quản lý Nhập kho & Điều chuyển Vật tư *(Chuẩn hóa từ màn hình UI mục 2)* | **Hoàng Trọng Đức Anh** *(TV5)* | `NhapKhoView` (`/warehouse/imports`) | `POST /api/v1/warehouse/imports` | `NhapKhoController` $\rightarrow$ `NhapKhoServiceImpl` $\rightarrow$ `PhieuKhoFactory`, `TonKhoServiceImpl`, `PhieuNhapDAO`, `TheKhoDAO` | `phieu_nhap_kho`, `muc_nhap_kho`, `ton_kho`, `the_kho`, `nhat_ky_kiem_toan` |
| **UC06** | Quản lý Xuất kho & Bàn giao Cấp phát *(Chuẩn hóa từ màn hình UI mục 3)* | **Đỗ Duy Đức** *(TV6)* | `XuatKhoView` (`/warehouse/exports`) | `POST /api/v1/warehouse/exports` | `XuatKhoController` $\rightarrow$ `XuatKhoServiceImpl` $\rightarrow$ `PhieuKhoFactory`, `TonKhoServiceImpl`, `PhieuXuatDAO`, `TheKhoDAO`, `TonKhoObserver` | `phieu_xuat_kho` *(gộp `ma_bbbg`)*, `muc_xuat_kho`, `ton_kho`, `the_kho`, `yeu_cau_cap_phat`, `v_canh_bao_ton_kho` *(View)* |
| **UC07** | Kiểm kê Kho hàng & Báo cáo Thống kê | **Hồ Hà An Nam (TV7)** | `KiemKeBaoCaoView` (`/inventory/audits`, `/reports/xnt`) | `POST /api/v1/inventory/audits`<br>`PUT /api/v1/inventory/audits/{maPhien}/approve`<br>`GET /api/v1/reports/xnt` | `KiemKeController` $\rightarrow$ `KiemKeServiceImpl` $\rightarrow$ `KiemKeDAO`, `PhieuNhapDAO`, `PhieuXuatDAO`, `TonKhoServiceImpl`, `TheKhoDAO` | `phien_kiem_ke`, `muc_kiem_ke`, `ton_kho`, `phieu_nhap_kho`, `phieu_xuat_kho`, `the_kho`, `v_bao_cao_xnt` *(View)*, `nhat_ky_kiem_toan` |

> **Kiến trúc 5 Tầng (`HCI` – `PD` – `DM` – `PA` – `Foundation`) & 4 Tầng Thực thi Runtime**: Toàn bộ hệ thống tuân thủ kiến trúc gói **5 tầng** trong [10-package-diagram.md](./10-package-diagram.md). Khi truy vết luồng xử lý thời gian thực (Sơ đồ Tuần tự & Real Use Cases bên dưới), các đường sống biểu diễn **4 tầng thực thi lúc chạy (4 runtime execution tiers)**: `View/Controller (HCI)` $\rightarrow$ `Service/Entity (PD)` $\rightarrow$ `DAM/DAO (DM)` $\rightarrow$ `PostgreSQL 16 / SMTP 587 (PA)`, với các ngoại lệ và tiện ích dùng chung từ tầng `Foundation`.

---

## RUC-01: Quản trị Người dùng & Phân quyền RBAC (`UC01`)

| Trường Đặc tả (`ca-su-dung-dac-ta.odt`) | Nội dung Thiết kế Chi tiết |
|:--|:--|
| **Tên ca sử dụng** | Quản trị Người dùng & Phân quyền RBAC (Mức Thiết kế) |
| **ID** | `UC01` (`RUC-01`) \| **Mức quan trọng**: Cao (Average — 10 UUCW) |
| **Tác nhân chính** | Quản trị viên hệ thống (`ROLE_ADMIN`) \| **Chủ trì (Owner)**: **Vũ Hòa Bình (TV1)** |
| **Loại Ca Sử Dụng** | Thực tế (Real / Design Use Case) — Hệ thống nội bộ Spring Boot + SPA |
| **Các bên liên quan và mối quan tâm** | - **Quản trị viên**: Cấp phát tài khoản chính xác, phân tách quyền theo nguyên tắc đặc quyền tối thiểu (`BR02`).<br>- **Cán bộ được cấp tài khoản**: Nhận thông tin truy cập qua email nội bộ và buộc đổi mật khẩu lần đầu (`BR40`).<br>- **Kiểm toán viên nội bộ**: Truy vết đầy đủ lịch sử thay đổi quyền trong `nhat_ky_kiem_toan` (`BR08`). |
| **Mô tả ngắn gọn** | Admin thao tác trên `UserRBACView` để tạo hồ sơ nhân sự, cấp tài khoản băm BCrypt, gán/thu hồi vai trò RBAC (`ROLE_ADMIN`, `ROLE_WAREHOUSE_MGR`, `ROLE_WAREHOUSE_STAFF`, `ROLE_DEPT_STAFF`) và gửi email thông báo. |
| **Kích hoạt** | Admin bấm nút **"Lưu Nhân viên & Cấp quyền"** hoặc **"Cập nhật Vai trò"** trên `UserRBACView` (`/admin/users-rbac`) \| **Loại**: Ngoại sinh (External UI Event) |
| **Các mối liên hệ** | **Tương tác**: `Quản trị viên`, `EmailService (SMTP 587)` \| **Bao gồm**: Không \| **Mở rộng**: Không \| **Khái quát hóa**: Không |

### Luồng sự kiện thông thường (Kiến trúc 5 Tầng — 4 Tầng Thực thi Runtime & REST/SQL)
1. Trên trình duyệt SPA (`<<view>> :UserRBACView`), Admin nhập `TaoTaiKhoanDTO` (`maNV`, `hoTen`, `cccd`, `email`, `dienThoai`, `chucVu`, `maPhongBan`, `tenDangNhap`, `dsMaVaiTro`) với JWT hợp lệ mang claim `ROLE_ADMIN`.
2. View gửi yêu cầu `POST /api/v1/admin/users-rbac` qua HTTPS (TLS 1.3, Nginx Port 443 $\rightarrow$ Spring Boot Port 8080).
3. Spring Security Filter xác thực JWT và kiểm tra quyền `USER_MANAGE` + `RBAC_ASSIGN` (`@PreAuthorize("hasRole('ADMIN')")`).
4. `<<controller>> :AuthController` kiểm tra Bean Validation (`@Valid`) và chuyển tiếp sang `AuthServiceImpl.taoTaiKhoanVaNhanVien(dto)` (`HD-01`).
5. `<<service>> :AuthServiceImpl` gọi `AuthDAM.existsByEmailOrCCCD(dto.email, dto.cccd)` truy vấn PostgreSQL kiểm tra `BR39` (CCCD & Email duy nhất).
6. Nếu hợp lệ, `AuthServiceImpl` sinh mật khẩu tạm ngẫu nhiên, băm một chiều bằng `BCryptPasswordEncoder` (`BR01`), khởi tạo thực thể `NhanVien` và `TaiKhoan` (trạng thái `CHO_KICH_HOAT` theo `BR40`).
7. Trong giao dịch ACID `@Transactional(isolation = READ_COMMITTED)`, `AuthDAM` thực thi tuần tự:
   - `INSERT INTO nhan_vien (...)`
   - `INSERT INTO tai_khoan (...)`
   - Vòng lặp `INSERT INTO tai_khoan_vai_tro (ten_dang_nhap, ma_vai_tro)`
   - `INSERT INTO nhat_ky_kiem_toan (ten_dang_nhap, hanh_dong='CREATE_ACCOUNT_RBAC', ...)` (`BR08`).
8. Sau khi PostgreSQL `COMMIT` thành công, `AuthServiceImpl` gọi `EmailService.guiThongBao(...)` qua SMTP TLS Port 587 gửi thông tin tài khoản tới `nv.email`.
9. `AuthController` trả về **HTTP `201 Created`** kèm `TaiKhoanDTO`; `UserRBACView` cập nhật bảng danh sách nhân sự và hiển thị thông báo thành công.

### Các luồng con & Luồng ngoại lệ (HTTP Status & Rollback)
- **Luồng con S1 (`capNhatPhanQuyenRBAC`)**: Admin gọi `PUT /api/v1/admin/users/{tenDangNhap}/roles` $\rightarrow$ thực thi `HD-02`: xóa tập cũ và ghi tập vai trò mới trong `tai_khoan_vai_tro`, ghi Audit Log (`UPDATE_ROLES_RBAC`), trả về **HTTP `200 OK`**.
- **Ngoại lệ E1 — Thiếu quyền (`403 Forbidden`)**: JWT không có `ROLE_ADMIN` $\rightarrow$ Spring Security từ chối trước khi vào Controller.
- **Ngoại lệ E2 — Dữ liệu không hợp lệ (`400 Bad Request`)**: Sai định dạng email/SĐT hoặc `dsMaVaiTro` rỗng $\rightarrow$ trả về `ErrorResponse` chi tiết từng trường.
- **Ngoại lệ E3 — Trùng Email/CCCD/Tên đăng nhập (`409 Conflict`)**: Vi phạm `BR39` hoặc `UNIQUE` constraint $\rightarrow$ ném `DuplicateResourceException`, rollback giao dịch SQL.
- **Ngoại lệ E4 — Lỗi máy chủ SMTP (`201 Created` kèm cảnh báo / Retry Queue)**: Lỗi SMTP không làm rollback việc tạo tài khoản trong PostgreSQL; đưa tác vụ gửi mail vào hàng đợi thử lại bất đồng bộ.

![Real Sequence UC01](../diagrams/real-seq-uc01-rbac.png)

---

## RUC-02: Quản lý Danh mục & Hồ sơ Vật tư, Thiết bị (`UC02`)

| Trường Đặc tả (`ca-su-dung-dac-ta.odt`) | Nội dung Thiết kế Chi tiết |
|:--|:--|
| **Tên ca sử dụng** | Quản lý Danh mục & Hồ sơ Vật tư, Thiết bị (Mức Thiết kế) |
| **ID** | `UC02` (`RUC-02`) \| **Mức quan trọng**: Cao (Complex — 15 UUCW) |
| **Tác nhân chính** | Quản lý kho (`ROLE_WAREHOUSE_MGR`) \| **Chủ trì (Owner)**: **Nguyễn Trung Ngân (TV4)** |
| **Loại Ca Sử Dụng** | Thực tế (Real / Design Use Case) |
| **Các bên liên quan và mối quan tâm** | - **Quản lý kho**: Chuẩn hóa cây danh mục không lặp vòng, thông số kỹ thuật, ĐVT và ngưỡng cảnh báo tồn tối thiểu (`nguongTonKho >= 0`).<br>- **Thủ kho & Phòng ban**: Dữ liệu danh mục chính xác để tìm kiếm nhanh, chỉ dẫn vị trí kệ và đối chiếu định mức. |
| **Mô tả ngắn gọn** | Quản lý kho thao tác trên `VatTuCatalogView` để quản trị cây danh mục đệ quy `danh_muc`, khai báo/cập nhật hồ sơ vật tư (`vat_tu`), cấu hình ngưỡng tồn an toàn và chuyển trạng thái lưu hành. |
| **Kích hoạt** | Quản lý kho bấm **"Lưu Nhóm Danh mục"** hoặc **"Lưu Hồ sơ Vật tư"** trên `VatTuCatalogView` (`/catalog/items`) \| **Loại**: Ngoại sinh |
| **Các mối liên hệ** | **Tương tác**: `Quản lý kho` \| **Bao gồm**: Không \| **Mở rộng**: Không \| **Khái quát hóa**: Không |

### Luồng sự kiện thông thường (Kiến trúc 5 Tầng — 4 Tầng Thực thi Runtime & REST/SQL)
1. **Nhánh cập nhật cây danh mục**: Trên `<<view>> :VatTuCatalogView`, Quản lý kho gửi `PUT /api/v1/catalog/categories/{maDM}` mang `DanhMucDTO` (`maDanhMuc`, `tenDanhMuc`, `maDanhMucCha`, `moTa`).
2. `<<controller>> :VatTuController` ủy quyền cho `VatTuServiceImpl.luuDanhMucVatTu(dto)` (`HD-03`).
3. `VatTuServiceImpl` lấy danh sách cây hiện tại từ `VatTuDAM.findAllCategories()`, chạy giải thuật DFS/tập tổ tiên để kiểm tra `BR11` (ngăn chặn `maDanhMucCha` trỏ vào chính nó hoặc nút con cháu gây chu trình vô hạn) và kiểm tra `BR10` (tên danh mục duy nhất trong cùng cấp cha).
4. Hợp lệ $\rightarrow$ `VatTuDAM` chạy `INSERT INTO danh_muc ... ON CONFLICT (ma_danh_muc) DO UPDATE ...` trong PostgreSQL 16 và trả về **HTTP `200 OK`**.
5. **Nhánh khai báo/cập nhật vật tư**: Quản lý kho gửi `POST /api/v1/catalog/items` (hoặc `PUT /api/v1/catalog/items/{maVT}`) mang `VatTuRequestDTO` (`maVT`, `tenVT`, `donViTinh`, `quyCach`, `nguongTonKho`, `maDanhMuc`, `trangThai`).
6. `VatTuServiceImpl.taoHoacCapNhatVatTu(dto)` (`HD-04`) kiểm tra `BR04` (`existsByMaVT`), `BR06` (`nguongToiThieu >= 0`, `INV-04`), `BR05` (thuộc danh mục hợp lệ), và `BR07` (cấm sửa `ma_vt` nếu đã có phát sinh trong `the_kho` / `chi_tiet_yeu_cau`).
7. Trong giao dịch `@Transactional`, `VatTuDAM` ghi vào bảng `vat_tu` (kèm thiết lập ngưỡng Min/Max trong `ton_kho` nếu có) và ghi `nhat_ky_kiem_toan`, trả về **HTTP `201 Created`** (hoặc **`200 OK`** nếu cập nhật).

### Các luồng con & Luồng ngoại lệ (HTTP Status & Rollback)
- **Luồng con S1 (Ngừng sử dụng vật tư — `BR09`)**: Gọi `PATCH /api/v1/catalog/items/{maVT}/status` chuyển `trang_thai = 'NGUNG_SU_DUNG'` thay vì `DELETE` vật lý khi vật tư đã phát sinh giao dịch.
- **Ngoại lệ E1 — Vi phạm chu trình cây (`400 Bad Request`)**: Phát hiện vòng lặp `BR11` hoặc `nguongTonKho < 0` (`BR06`) $\rightarrow$ ném `BusinessRuleException`, không ghi DB.
- **Ngoại lệ E2 — Xóa danh mục đang có vật tư/con (`409 Conflict`)**: Vi phạm `BR12` $\rightarrow$ từ chối xóa, giữ nguyên trạng thái CSDL.
- **Ngoại lệ E3 — Trùng mã vật tư (`409 Conflict`)**: Vi phạm `BR04` khi thêm mới $\rightarrow$ rollback và trả mã lỗi `DUPLICATE_ITEM_CODE`.

![Real Sequence UC02](../diagrams/real-seq-uc02-vattu.png)

---

## RUC-03: Lập & Theo dõi Yêu cầu Cấp phát Vật tư (`UC03`)

| Trường Đặc tả (`ca-su-dung-dac-ta.odt`) | Nội dung Thiết kế Chi tiết |
|:--|:--|
| **Tên ca sử dụng** | Lập & Theo dõi Yêu cầu Cấp phát Vật tư (Mức Thiết kế) |
| **ID** | `UC03` (`RUC-03`) \| **Mức quan trọng**: Cao (Complex — 15 UUCW) |
| **Tác nhân chính** | Đại diện Phòng ban (`ROLE_DEPT_STAFF`) \| **Chủ trì (Owner)**: **Lý Công Hiếu (TV2)** |
| **Loại Ca Sử Dụng** | Thực tế (Real / Design Use Case) |
| **Các bên liên quan và mối quan tâm** | - **Đại diện Phòng ban**: Đề xuất đúng loại và số lượng vật tư phục vụ công tác, theo dõi tiến độ minh bạch.<br>- **Quản lý kho**: Nhận kịp thời thông báo phiếu mới để thẩm định định mức. |
| **Mô tả ngắn gọn** | Cán bộ phòng ban thao tác trên `YeuCauCapPhatView` để tạo phiếu đề nghị cấp phát (`YC-YYYYMMDD-XXX`), đối chiếu định mức kỳ `phong_ban.han_muc_ky`, lưu trạng thái `CHO_DUYET`, theo dõi timeline và hủy phiếu khi chưa duyệt. |
| **Kích hoạt** | Đại diện phòng ban bấm **"Gửi Yêu cầu Cấp phát"** trên `YeuCauCapPhatView` (`/allocations/requests`) \| **Loại**: Ngoại sinh |
| **Các mối liên hệ** | **Tương tác**: `Đại diện Phòng ban`, `EmailService (SMTP 587)` \| **Bao gồm**: Không \| **Mở rộng**: `UC04` \| **Khái quát hóa**: Không |

### Luồng sự kiện thông thường (Kiến trúc 5 Tầng — 4 Tầng Thực thi Runtime & REST/SQL)
1. Trên `<<view>> :YeuCauCapPhatView`, cán bộ phòng ban chọn vật tư đang lưu hành (`DANG_SU_DUNG`), nhập mục đích sử dụng (`BR33`), ngày cần nhận (`BR36`) và danh sách `soLuongYeuCau > 0` (`BR34`), rồi bấm gửi.
2. View gửi `POST /api/v1/allocations/requests` với payload `YeuCauRequestDTO`.
3. `<<controller>> :YeuCauCapPhatController` trích xuất `maNV` và `maPhongBan` từ JWT Principal (tránh giả mạo đơn vị khác), gọi `YeuCauCapPhatServiceImpl.lapYeuCauCapPhat(dto)` (`HD-05`).
4. `YeuCauCapPhatServiceImpl` kiểm tra toàn bộ quy tắc `BR33`, `BR34`, `BR36` và gọi `YeuCauCapPhatDAM.checkDepartmentQuota(maPhongBan)` đối soát `han_muc_ky` *(hạn mức cấp phát nội bộ tính theo **đơn vị quy chuẩn định mức kỳ**, không mang ý nghĩa giá mua bán thương mại)* trong bảng `phong_ban` (`BR35`). Nếu vượt định mức kỳ, hệ thống gắn cờ `vuotDinhMuc = true` để đính kèm cảnh báo cho người duyệt (vẫn cho phép trình duyệt kèm giải trình).
5. Service sinh mã tự động `YC-YYYYMMDD-XXX` (`BR32`), khởi tạo `YeuCauCapPhat` (trạng thái `CHO_DUYET`) cùng tập các đối tượng con `ChiTietYeuCau`.
6. Trong `@Transactional`, `YeuCauCapPhatDAM` thực thi `INSERT INTO yeu_cau_cap_phat` + batch `INSERT INTO chi_tiet_yeu_cau` + `INSERT INTO nhat_ky_kiem_toan` và `COMMIT`.
7. Service gọi `EmailService.guiThongBao(...)` gửi thông báo đến Quản lý kho và trả về **HTTP `201 Created`** kèm `YeuCauResponseDTO`.

### Các luồng con & Luồng ngoại lệ (HTTP Status & Rollback)
- **Luồng con S1 (Hủy phiếu yêu cầu — `HD-06`)**: Khi phiếu còn ở trạng thái `CHO_DUYET`, cán bộ gọi `DELETE /api/v1/allocations/requests/{maYC}` $\rightarrow$ chuyển trạng thái sang `DA_HUY`, trả **HTTP `200 OK`**.
- **Ngoại lệ E1 — Dữ liệu dòng vật tư không hợp lệ (`400 Bad Request`)**: `dsChiTiet` rỗng, `soLuongYeuCau <= 0` (`BR34`), thiếu mục đích (`BR33`) hoặc ngày cần nhận trong quá khứ (`BR36`) $\rightarrow$ rollback và báo lỗi chi tiết.
- **Ngoại lệ E2 — Không thể hủy phiếu đã duyệt (`409 Conflict`)**: Nếu gọi hủy khi phiếu đã ở `DA_DUYET` hoặc `HOAN_THANH` $\rightarrow$ ném `InvalidStateTransitionException`.

![Real Sequence UC03](../diagrams/real-seq-uc03-yeucau.png)

---

## RUC-04: Thẩm định & Phê duyệt Yêu cầu Cấp phát (`UC04`)

| Trường Đặc tả (`ca-su-dung-dac-ta.odt`) | Nội dung Thiết kế Chi tiết |
|:--|:--|
| **Tên ca sử dụng** | Thẩm định & Phê duyệt Yêu cầu Cấp phát (Mức Thiết kế) |
| **ID** | `UC04` (`RUC-04`) \| **Mức quan trọng**: Trung bình (Average — 10 UUCW) |
| **Tác nhân chính** | Quản lý kho (`ROLE_WAREHOUSE_MGR`) \| **Chủ trì (Owner)**: **Phạm Duy Hiếu (TV3)** |
| **Loại Ca Sử Dụng** | Thực tế (Real / Design Use Case) |
| **Các bên liên quan và mối quan tâm** | - **Quản lý kho**: Phân bổ hợp lý dựa trên tồn kho khả dụng thực tế (`soLuong - soLuongDaGiuCho`), chống duyệt vượt tồn hoặc duyệt nhầm kho đang khóa kiểm kê.<br>- **Thủ kho**: Nhận lệnh xuất kho tự động sau khi duyệt.<br>- **Phòng ban**: Nhận kết quả duyệt/từ chối rõ ràng qua email. |
| **Mô tả ngắn gọn** | Quản lý kho thẩm định hàng đợi `CHO_DUYET` trên `PheDuyetYeuCauView`, đối soát tồn khả dụng, giữ chỗ tồn kho (`so_luong_da_giu_cho`) khi duyệt toàn phần/một phần hoặc từ chối kèm lý do bắt buộc (`BR37`). |
| **Kích hoạt** | Quản lý kho bấm **"Phê duyệt Cấp phát"** hoặc **"Từ chối Yêu cầu"** trên `PheDuyetYeuCauView` (`/allocations/approvals`) \| **Loại**: Ngoại sinh |
| **Các mối liên hệ** | **Tương tác**: `Quản lý kho`, `EmailService (SMTP 587)` \| **Bao gồm**: Được `UC06` include \| **Mở rộng**: Mở rộng từ `UC03` \| **Khái quát hóa**: Không |

### Luồng sự kiện thông thường (Kiến trúc 5 Tầng — 4 Tầng Thực thi Runtime & REST/SQL)
1. Quản lý kho mở chi tiết một phiếu `CHO_DUYET` trên `<<view>> :PheDuyetYeuCauView`, nhập `PheDuyetDTO` (chọn kho xuất, số lượng duyệt từng dòng hoặc chọn từ chối) và gửi `PUT /api/v1/allocations/requests/{maYC}/decision`.
2. `<<controller>> :YeuCauCapPhatController` điều hướng theo loại quyết định sang `YeuCauCapPhatServiceImpl.pheDuyetYeuCau(...)` (`HD-07`) hoặc `tuChoiYeuCau(...)` (`HD-08`).
3. **Nhánh Phê duyệt (`pheDuyetYeuCau`)**:
   - Trong `@Transactional`, đọc `yeu_cau_cap_phat` và `chi_tiet_yeu_cau`, kiểm tra trạng thái phải là `CHO_DUYET`.
   - Với từng dòng vật tư duyệt: kiểm tra `0 <= soLuongDuyet <= soLuongYeuCau` (`BR38`), rồi gọi `TonKhoServiceImpl.giuChoTonKho(maKhoXuat, maVT, soLuongDuyet)`.
   - `TonKhoDAM` thực thi khóa bi quan cấp dòng `SELECT * FROM ton_kho WHERE ma_kho=? AND ma_vt=? FOR UPDATE` trên PostgreSQL 16; kiểm tra `!dang_khoa_kiem_ke` (`BR23`) và `(so_luong_thuc_te - so_luong_da_giu_cho) >= soLuongDuyet` (`BR21`).
   - Cộng `so_luong_da_giu_cho += soLuongDuyet`, cập nhật `yeu_cau_cap_phat.trang_thai = 'DA_DUYET'`, lưu vết vào `lich_su_phe_duyet` (`ma_nv_duyet`, `quyet_dinh`, `thoi_diem`), lưu `so_luong_duyet` vào `chi_tiet_yeu_cau` và ghi `nhat_ky_kiem_toan`.
4. **Nhánh Từ chối (`tuChoiYeuCau`)**:
   - Kiểm tra `lyDoTuChoi` khác rỗng (`BR37`), cập nhật `trang_thai = 'TU_CHOI'`, lưu `ly_do_tu_choi` và ghi `lich_su_phe_duyet`.
5. Sau khi `COMMIT`, gửi email thông báo kết quả về phòng ban qua `EmailService` và trả về **HTTP `200 OK`**.

### Các luồng con & Luồng ngoại lệ (HTTP Status & Rollback)
- **Ngoại lệ E1 — Thiếu lý do từ chối (`400 Bad Request`)**: Vi phạm `BR37` hoặc `soLuongDuyet > soLuongYeuCau` (`BR38`) $\rightarrow$ rollback ngay lập tức.
- **Ngoại lệ E2 — Tồn khả dụng không đủ (`409 Conflict`)**: `(so_luong_thuc_te - so_luong_da_giu_cho) < soLuongDuyet` (`BR21`) $\rightarrow$ rollback toàn bộ thao tác giữ chỗ của các dòng trước đó.
- **Ngoại lệ E3 — Kho đang khóa kiểm kê (`423 Locked`)**: `dang_khoa_kiem_ke = TRUE` (`BR23`) $\rightarrow$ thông báo kho đang kiểm kê không thể cấp phát.

![Real Sequence UC04](../diagrams/real-seq-uc04-duyet.png)

---

## RUC-05: Quản lý Nhập kho & Điều chuyển Vật tư (`UC05`)

> **Chuẩn hóa mã UC**: Giao diện "Lập Phiếu Nhập Kho Nội bộ" (từng bị ghi nhầm mã `UC06` trong `15-ui-design.md` mục 2) được ánh xạ chuẩn xác về **`UC05`** theo BFD và Use Case Catalog.

| Trường Đặc tả (`ca-su-dung-dac-ta.odt`) | Nội dung Thiết kế Chi tiết |
|:--|:--|
| **Tên ca sử dụng** | Quản lý Nhập kho & Điều chuyển Vật tư (Mức Thiết kế) |
| **ID** | `UC05` (`RUC-05`) \| **Mức quan trọng**: Rất cao (Complex — 15 UUCW) |
| **Tác nhân chính** | Thủ kho / NV Kho (`ROLE_WAREHOUSE_STAFF`) \| **Chủ trì (Owner)**: **Hoàng Trọng Đức Anh (TV5)** |
| **Loại Ca Sử Dụng** | Thực tế (Real / Design Use Case) — Web + PDA Barcode Scanner |
| **Các bên liên quan và mối quan tâm** | - **Thủ kho**: Nhập nhanh bằng quét mã vạch PDA, chỉ định đúng vị trí kệ `vi_tri_kho`, đối soát khớp số lượng điều chuyển.<br>- **Quản lý kho**: Đảm bảo mọi biến động tăng tồn đều được ghi sổ cái `the_kho` bất biến. |
| **Mô tả ngắn gọn** | Thủ kho lập phiếu nhập kho (`PNK-YYYYMMDD-XXX`) trên `NhapKhoView` cho 4 lý do nội bộ (`PHAN_BO_CAP_TREN`, `HOAN_NHAP_PHONG_BAN`, `CHUYEN_KHO_DEN`, `CAN_DOI_KIEM_KE`), khởi tạo đối tượng qua `PhieuKhoFactory`, cộng tồn kho nguyên tử và ghi `the_kho`. |
| **Kích hoạt** | Thủ kho bấm **"Lưu & Xác nhận Nhập"** trên `NhapKhoView` (`/warehouse/imports`) \| **Loại**: Ngoại sinh |
| **Các mối liên hệ** | **Tương tác**: `Thủ kho / NV Kho`, `PDA Barcode Browser` \| **Bao gồm**: Không \| **Mở rộng**: Không \| **Khái quát hóa**: Không |

### Luồng sự kiện thông thường (Kiến trúc 5 Tầng — 4 Tầng Thực thi Runtime & REST/SQL)
1. Trên `<<view>> :NhapKhoView` (hỗ trợ cả Desktop SPA và PDA quét mã vạch), Thủ kho chọn kho nhận, lý do nhập, đơn vị giao / kho nguồn (nếu `CHUYEN_KHO_DEN`), thêm từng dòng vật tư kèm `soLuong > 0` (`BR15`) và `maViTri`.
2. View gửi `POST /api/v1/warehouse/imports` mang `PhieuNhapRequestDTO`.
3. `<<controller>> :NhapKhoController` kiểm tra `@PreAuthorize("hasAuthority('STOCK_IN')")` và gọi `NhapKhoServiceImpl.taoPhieuNhapKho(dto)` (`HD-09`).
4. Trong `@Transactional`, `NhapKhoServiceImpl`:
   - Gọi `PhieuKhoFactory.createPhieuNhap(dto)` tạo đối tượng `PhieuNhapKho` (trạng thái `DA_XAC_NHAN`) và danh sách `MucNhap` (`Creator` pattern).
   - Kiểm tra từng mã vật tư đang ở trạng thái `DANG_SU_DUNG` (`BR16`) và nếu là `CHUYEN_KHO_DEN`, đối soát chứng từ xuất kho nguồn tương ứng (`BR25`).
   - Lưu `phieu_nhap_kho` và `muc_nhap_kho` qua `PhieuNhapDAO`.
   - Với mỗi dòng nhập: gọi `TonKhoServiceImpl.congTonKho(maKho, maVT, soLuong)` (`HD-10`). `TonKhoDAO` khóa dòng `SELECT ... FOR UPDATE`, kiểm tra `!dang_khoa_kiem_ke` (`BR27`), cộng `so_luong_thuc_te += soLuong` (hoặc `INSERT` mới nếu kho chưa từng lưu mặt hàng đó).
   - Ghi bút toán bất biến vào `the_kho` (`loai_phat_sinh = 'NHAP_KHO'`, `so_luong_bien_dong = +soLuong`, `ton_luy_ke_sau_gd = soLuongMoi`) qua `TheKhoDAO`.
5. `COMMIT` giao dịch PostgreSQL và trả về **HTTP `201 Created`** kèm `PhieuNhapResponseDTO`.

### Các luồng con & Luồng ngoại lệ (HTTP Status & Rollback)
- **Ngoại lệ E1 — Số lượng $\le 0$ hoặc vật tư ngừng lưu hành (`400 Bad Request`)**: Vi phạm `BR15`, `BR16` $\rightarrow$ rollback.
- **Ngoại lệ E2 — Kho đang bị khóa kiểm kê (`423 Locked`)**: `ton_kho.dang_khoa_kiem_ke = TRUE` (`BR27`) $\rightarrow$ rollback toàn bộ phiếu nhập.
- **Ngoại lệ E3 — Phiếu điều chuyển không khớp kho nguồn (`409 Conflict`)**: Vi phạm `BR25` $\rightarrow$ từ chối xác nhận nhập điều chuyển.

![Design Sequence UC05](../diagrams/sequence-nhap-kho.png)

---

## RUC-06: Quản lý Xuất kho & Bàn giao Cấp phát (`UC06`)

> **Chuẩn hóa mã UC**: Giao diện "Lập Phiếu Xuất Kho Cấp phát Nội bộ" (từng bị ghi nhầm mã `UC07` trong `15-ui-design.md` mục 3) được ánh xạ chuẩn xác về **`UC06`** theo BFD và Use Case Catalog.

| Trường Đặc tả (`ca-su-dung-dac-ta.odt`) | Nội dung Thiết kế Chi tiết |
|:--|:--|
| **Tên ca sử dụng** | Quản lý Xuất kho & Bàn giao Cấp phát (Mức Thiết kế) |
| **ID** | `UC06` (`RUC-06`) \| **Mức quan trọng**: Rất cao (Complex — 15 UUCW) |
| **Tác nhân chính** | Thủ kho / NV Kho (`ROLE_WAREHOUSE_STAFF`) \| **Chủ trì (Owner)**: **Đỗ Duy Đức (TV6)** |
| **Loại Ca Sử Dụng** | Thực tế (Real / Design Use Case) — Web + PDA Barcode Scanner |
| **Các bên liên quan và mối quan tâm** | - **Thủ kho**: Xuất đúng số lượng đã duyệt, lập biên bản bàn giao ký nhận 2 bên, tuyệt đối chống xuất âm kho.<br>- **Cán bộ phòng ban nhận**: Kiểm đếm hiện vật và ký xác nhận bàn giao (`ma_bbbg`, `xac_nhan_hai_ben` trên `phieu_xuat_kho`).<br>- **Quản lý kho**: Nhận cảnh báo tức thời khi tồn sau xuất chạm ngưỡng an toàn (`BR06`). |
| **Mô tả ngắn gọn** | Thủ kho lập phiếu xuất kho (`PXK-YYYYMMDD-XXX`) trên `XuatKhoView` căn cứ theo yêu cầu `DA_DUYET` (hoặc điều chuyển/thanh lý/cân đối), trừ tồn nguyên tử, giải phóng giữ chỗ, ghi nhận ký nhận bàn giao (`BBBG-YYYYMMDD-XXX`), ghi `the_kho`, đóng yêu cầu `HOAN_THANH` và kích hoạt `TonKhoObserver` cảnh báo tồn thấp (`v_canh_bao_ton_kho`). |
| **Kích hoạt** | Thủ kho bấm **"Lưu & Xác nhận Xuất"** trên `XuatKhoView` (`/warehouse/exports`) \| **Loại**: Ngoại sinh |
| **Các mối liên hệ** | **Tương tác**: `Thủ kho / NV Kho`, `EmailService (SMTP 587)` \| **Bao gồm**: `UC04` \| **Mở rộng**: Không \| **Khái quát hóa**: Không |

### Luồng sự kiện thông thường (Kiến trúc 5 Tầng — 4 Tầng Thực thi Runtime & REST/SQL)
1. Trên `<<view>> :XuatKhoView`, Thủ kho chọn phiếu yêu cầu `DA_DUYET` (`BR22`), kiểm đếm thực tế tại kệ, nhập thông tin đại diện nhận và bấm xác nhận xuất kho.
2. View gửi `POST /api/v1/warehouse/exports` với payload `PhieuXuatRequestDTO`.
3. `<<controller>> :XuatKhoController` kiểm tra quyền `STOCK_OUT` và gọi `XuatKhoServiceImpl.taoPhieuXuatKho(dto)` (`HD-11`).
4. Trong `@Transactional`, `XuatKhoServiceImpl`:
   - Kiểm tra trạng thái `YeuCauCapPhat` phải là `DA_DUYET` và `soLuongThucXuat <= soLuongDuyet` (`BR38`).
   - Dùng `PhieuKhoFactory.createPhieuXuat(dto)` tạo `PhieuXuatKho` và các `MucXuat`.
   - Với mỗi mục: gọi `TonKhoServiceImpl.truTonKho(maKho, maVT, soLuongThucXuat)` (`HD-12`). `TonKhoDAO` khóa dòng `SELECT ... FOR UPDATE`, kiểm tra `!dang_khoa_kiem_ke` (`BR23`) và `so_luong_thuc_te >= soLuongThucXuat` (`BR21`), đồng thời giải phóng phần đã giữ chỗ `so_luong_da_giu_cho = GREATEST(0, so_luong_da_giu_cho - soLuongDuyet)` và trừ `so_luong_thuc_te -= soLuongThucXuat` (`BR24`).
   - Lưu `phieu_xuat_kho` (kèm `ma_bbbg`, `thoi_gian_ky_nhan`, `xac_nhan_hai_ben = TRUE`), `muc_xuat_kho`, và ghi bút toán âm vào `the_kho` (`loai_giao_dich = 'XUAT_KHO'`, `so_luong_phat_sinh = -soLuongThucXuat`).
   - Cập nhật `yeu_cau_cap_phat.trang_thai = 'HOAN_THANH'`.
5. Nếu tồn sau xuất `soLuongMoi <= tonKho.nguongToiThieu` (`BR06`), `TonKhoServiceImpl` (kế thừa `TonKhoSubject`) gọi `notifyObservers(...)` $\rightarrow$ `LowStockAlertObserver` truy vấn/đồng bộ cảnh báo trên `v_canh_bao_ton_kho` và gửi email cảnh báo đỏ tới Quản lý kho; `AuditLogObserver` ghi `nhat_ky_kiem_toan`.
6. Trả về **HTTP `201 Created`** kèm `PhieuXuatResponseDTO`.

### Các luồng con & Luồng ngoại lệ (HTTP Status & Rollback)
- **Ngoại lệ E1 — Yêu cầu chưa ở trạng thái `DA_DUYET` (`409 Conflict`)**: Vi phạm `BR22` $\rightarrow$ không cho phép xuất cấp phát.
- **Ngoại lệ E2 — Xuất âm kho (`409 Conflict`)**: `so_luong_thuc_te < soLuongThucXuat` (`BR21`) $\rightarrow$ ném `InsufficientStockException`, rollback toàn bộ transaction.
- **Ngoại lệ E3 — Kho đang khóa kiểm kê (`423 Locked`)**: `dang_khoa_kiem_ke = TRUE` (`BR23`) $\rightarrow$ chặn xuất kho, rollback.

![Design Sequence UC06](../diagrams/sequence-xuat-kho.png)

---

## RUC-07: Kiểm kê Kho hàng & Báo cáo Thống kê (`UC07`)

| Trường Đặc tả (`ca-su-dung-dac-ta.odt`) | Nội dung Thiết kế Chi tiết |
|:--|:--|
| **Tên ca sử dụng** | Kiểm kê Kho hàng & Báo cáo Thống kê (Mức Thiết kế) |
| **ID** | `UC07` (`RUC-07`) \| **Mức quan trọng**: Rất cao (Complex — 15 UUCW) |
| **Tác nhân chính** | Quản lý kho (`ROLE_WAREHOUSE_MGR`) \| **Chủ trì (Owner)**: **Hồ Hà An Nam (TV7)** |
| **Loại Ca Sử Dụng** | Thực tế (Real / Design Use Case) — Web + PDA Count Sheet + Apache POI / JasperReports |
| **Các bên liên quan và mối quan tâm** | - **Quản lý kho**: Đảm bảo tồn kho sổ sách khớp 100% thực tế, không bị biến động giao dịch trong lúc đếm, giải trình rõ nguyên nhân thừa/thiếu.<br>- **Ban Giám đốc & Phòng KHTC**: Nhận báo cáo Xuất–Nhập–Tồn (`BR41`) và báo cáo cấp phát theo phòng ban chính xác. |
| **Mô tả ngắn gọn** | Quản lý kho khởi tạo phiên kiểm kê trên `KiemKeBaoCaoView`, chốt tồn sổ sách và khóa kho (`dang_khoa_kiem_ke = TRUE`), nhập kết quả đếm thực tế, duyệt giải trình để tự động sinh phiếu nhập/xuất cân đối kho, mở khóa kho và kết xuất báo cáo Excel/PDF. |
| **Kích hoạt** | Quản lý kho bấm **"Khởi tạo Phiên Kiểm kê"** / **"Phê duyệt Cân bằng Kho"** / **"Xuất Báo cáo XNT"** trên `KiemKeBaoCaoView` (`/inventory/audits`) \| **Loại**: Ngoại sinh |
| **Các mối liên hệ** | **Tương tác**: `Quản lý kho` \| **Bao gồm**: Không \| **Mở rộng**: Không \| **Khái quát hóa**: Không |

### Luồng sự kiện thông thường (Kiến trúc 5 Tầng — 4 Tầng Thực thi Runtime & REST/SQL)
1. **Khởi tạo & Chốt số dư (`khoiTaoPhienKiemKe` — `HD-13`)**: Quản lý kho gửi `POST /api/v1/inventory/audits`. `KiemKeServiceImpl` kiểm tra `BR26` (`NOT EXISTS` phiên đang mở trên `maKho`), khóa `ton_kho` thuộc kho (`UPDATE ton_kho SET dang_khoa_kiem_ke = TRUE` — `BR27`), chụp ảnh số dư sổ sách lưu vào `phien_kiem_ke` (`DANG_KIEM_DEM`) và `muc_kiem_ke`, trả về **HTTP `201 Created`**.
2. **Ghi nhận đếm thực tế**: Thủ kho/Hội đồng nhập `so_luong_thuc_te` qua `PUT /api/v1/inventory/audits/{maPhien}/counts` (hỗ trợ PDA). Hệ thống tự tính `chenh_lech = so_luong_thuc_te - so_luong_so_sach`.
3. **Phê duyệt & Tự động cân bằng (`pheDuyetVaCanBangKho` — `HD-14`)**: Quản lý kho gửi `PUT /api/v1/inventory/audits/{maPhien}/approve` kèm danh sách giải trình (`MucKiemKeDTO`).
4. Trong `@Transactional`, `KiemKeServiceImpl`:
   - Kiểm tra mọi dòng có `chenhLech != 0` phải có `lyDoChenhLech` khác rỗng (`BR28`).
   - Với mỗi dòng có `chenhLech > 0` (Thừa): tự động gọi `PhieuNhapDAO` tạo phiếu nhập cân đối (`ly_do_nhap = 'CAN_DOI_KIEM_KE'`), cộng `ton_kho` và ghi `the_kho` (`DIEU_CHINH_KIEM_KE`).
   - Với mỗi dòng có `chenhLech < 0` (Thiếu): tự động gọi `PhieuXuatDAO` tạo phiếu xuất cân đối (`ly_do_xuat = 'CAN_DOI_KIEM_KE'`), trừ `ton_kho` bằng `abs(chenhLech)` và ghi `the_kho` (`DIEU_CHINH_KIEM_KE`).
   - Cập nhật `phien_kiem_ke.trang_thai = 'DA_PHE_DUYET'`, `ngay_hoan_tat = NOW()`, mở khóa kho (`SET dang_khoa_kiem_ke = FALSE`), ghi `nhat_ky_kiem_toan` và trả về **HTTP `200 OK`** kèm `BaoCaoChenhLechDTO`.
5. **Kết xuất Báo cáo (`GET /api/v1/reports/xnt?from=...&to=...&format=xlsx|pdf`)**: Tổng hợp từ bảng `the_kho`, `phieu_nhap_kho`, `phieu_xuat_kho` bảo đảm công thức `Tồn cuối = Tồn đầu + Nhập - Xuất` (`BR41`) và trả về luồng file `.xlsx` / `.pdf`.

### Các luồng con & Luồng ngoại lệ (HTTP Status & Rollback)
- **Ngoại lệ E1 — Kho đã có phiên kiểm kê đang mở (`409 Conflict`)**: Vi phạm `BR26` $\rightarrow$ không cho mở song song 2 phiên cùng kho.
- **Ngoại lệ E2 — Thiếu lý do giải trình sai lệch (`400 Bad Request`)**: `chenhLech != 0` nhưng `lyDoChenhLech` trống (`BR28`) $\rightarrow$ rollback, giữ nguyên trạng thái khóa kho để bổ sung giải trình.
- **Ngoại lệ E3 — Số đếm thực tế âm (`400 Bad Request`)**: Vi phạm `CHECK (so_luong_thuc_te >= 0)` $\rightarrow$ từ chối lưu.

![Design Sequence UC07](../diagrams/sequence-kiem-ke.png)
