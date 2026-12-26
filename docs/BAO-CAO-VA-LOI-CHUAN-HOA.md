# Báo cáo vá lỗi và chuẩn hóa hệ thống G8 (IT3120)

## 1. Thông tin chung

| Mục | Chi tiết |
| --- | --- |
| **Dự án** | G8 – Hệ thống Quản lý Sản phẩm và Kho hàng Nội bộ (IT3120) |
| **Ngày báo cáo** | 26/12/2026 |
| **Nhánh vá lỗi** | `fix/chuan-hoa-it3120-bao-mat-nghiep-vu` (tách từ `main` @ `5932184`) |
| **Chuẩn đối chiếu** | Báo cáo chuẩn IT3120 (`BaoCaoChuan_G8_IT3120.md` đồng bộ với tài liệu Google Docs nhóm) |
| **Phạm vi thay đổi** | Database (SQL/H2), Backend Spring Boot 3, Frontend Web SPA, Infra Docker/Nginx, Tài liệu & Kiểm thử |
| **Kết quả kiểm thử** | `11/11` JUnit 5 / MockMvc tests PASS (`BUILD SUCCESS`), `5/5` file JS SPA qua `node --check` không lỗi cú pháp |

> **Lưu ý:** Nhánh `main` không bị chỉnh sửa trực tiếp. Tất cả thay đổi được đưa lên nhánh riêng để các thành viên review trước khi merge.

---

## 2. Tổng hợp các nhóm lỗi đã vá

### Nhóm 1 — Bảo mật & Phân quyền nghiêm ngặt (RBAC `BR02`, `BR40`, H2, Dashboard)
- **`JwtAuthenticationFilter.java`**: Kiểm tra trạng thái tài khoản trực tiếp từ DB (`TaiKhoanDAM`) ở mỗi request; tài khoản bị khóa/vô hiệu hóa trả `401`. Cưỡng chế **`BR40`**: khi `bat_buoc_doi_mk = true`, chặn `403` trên toàn bộ `/api/v1/**` trừ `/auth/change-password`, `/auth/me`, `/health`.
- **`SecurityConfig.java`**: Bổ sung `frameOptions().sameOrigin()`, giới hạn `/h2-console/**` chỉ mở ở profile `demo`/`test`, đổi mặc định sang `.anyRequest().authenticated()`.
- **`DashboardService.java`**: Chỉ trả `hoatDongGanDay` (Audit Log) khi người gọi có quyền `ROLE_ADMIN`.
- **Siết chặt `@PreAuthorize` theo đúng ma trận `BR02`**:
  - Bỏ quyền vượt cấp của `ROLE_ADMIN` ở tạo/sửa yêu cầu cấp phát và xem báo cáo XNT / phòng ban.
  - Tách rạch ròi `ROLE_WAREHOUSE_STAFF` cho thao tác tạo `PNK`/`PXK` và hủy phiếu xuất; `ROLE_DEPT_STAFF` cho tạo/sửa yêu cầu cấp phát.
  - Bổ sung API quản lý quyền vai trò: `GET /api/v1/admin/permissions`, `PUT /api/v1/admin/roles/{maVaiTro}/permissions`.
  - Bổ sung API lookup `GET /api/v1/catalog/departments` cho Frontend (`UC03`/`UC06`) để khắc phục lỗi `403` trên Console khi người dùng không phải admin mở màn hình yêu cầu/xuất kho.

### Nhóm 2 — Luồng Cấp phát & Xuất kho BBBG 2 bước (`UC03`, `UC04`, `UC06 E4`)
- **Cột `ma_kho_duyet` trong `yeu_cau_cap_phat`**: Cập nhật đồng bộ ở `database/schema.sql`, `backend/src/main/resources/db/schema-h2.sql`, `database/seed-data.sql`, `backend/src/main/resources/db/seed-h2.sql` để lưu kho được Quản lý kho phê duyệt. Khi xuất kho, hệ thống bắt buộc xuất đúng từ `ma_kho_duyet`.
- **Chuẩn hóa luồng Biên bản bàn giao (BBBG) 2 bước (`XuatKhoService`)**:
  - Khi `xacNhanHaiBen = false`: phiếu xuất được tạo ở trạng thái `MOI_TAO`, yêu cầu chuyển `DANG_CAP_PHAT` và **chưa trừ tồn kho**.
  - Khi xác nhận bàn giao (`POST /api/v1/exports/{id}/handover`): phiếu chuyển `DA_XAC_NHAN`, thực hiện trừ tồn kho, ghi thẻ kho và chuyển yêu cầu sang `DA_CAP_PHAT`.
- **Bổ sung thao tác còn thiếu**:
  - Hủy phiếu xuất chưa xác nhận (`POST /api/v1/exports/{id}/cancel`, **`UC06 E4`**).
  - Chỉnh sửa yêu cầu cấp phát ở trạng thái nháp (`PUT /api/v1/requests/{maYeuCau}`), kiểm tra chủ sở hữu phòng ban.
  - Kiểm tra tính nhất quán trạng thái duyệt `DUYET_TOAN_PHAN` / `DUYET_MOT_PHAN` và gửi email thông báo Quản lý kho khi gửi duyệt.

### Nhóm 3 — Quy tắc nghiệp vụ & Toàn vẹn dữ liệu (`BR05`, `BR09`, `BR10`, `BR14`, `BR25`, `BR27`, `BR28`, `BR35`, `BR38`, `BR41`)
- **`BR05`**: Lọc chỉ cho phép chọn danh mục lá khi tạo/sửa vật tư trên Frontend; hoàn thiện CRUD Kho & Vị trí kho (kiểm tra ràng buộc tham chiếu trước khi xóa, chặn gán thủ công trạng thái `TAM_KHOA_KIEM_KE`).
- **`BR09`**: Kiểm tra tổng tồn kho toàn hệ thống phải `= 0` (`TonKhoDAM.sumTotalStockByVatTu`) trước khi chuyển vật tư sang `NGUNG_SU_DUNG`.
- **`BR10`**: Chặn trùng tên danh mục cùng cấp cha (`DanhMucDAM.existsByNameAndParent`).
- **`BR14` & `BR25`**: Bắt buộc `maKhoNguon` (nhập điều chuyển) và `maKhoNhan` (xuất điều chuyển); đối soát số lượng điều chuyển 2 chiều (`PhieuNhapKhoDAM.findPendingTransferQuantity`).
- **`BR27`**: Kiểm tra trạng thái khóa kho dựa trên phiên kiểm kê đang mở (`TonKhoDAM.isKhoLocked` truy vấn `phien_kiem_ke`).
- **`BR28` & vòng đời `UC07`**: Bổ sung `POST /start` (`MOI_TAO -> DANG_KIEM_DEM`), `PATCH /explanations` (nhập/sửa giải trình chênh lệch ở trạng thái `CHO_DUYET_KQ`), `POST /cancel` (`DA_HUY` và mở khóa kho).
- **`BR35` & `BR38`**: Chặn trùng dòng vật tư trong cùng phiếu `YC`/`PNK`/`PXK`; kiểm tra phòng ban đang hoạt động và cảnh báo định mức (`BR35`); kiểm tra trạng thái vật tư khi xuất kho.
- **`BR41` & cân bằng dữ liệu mẫu**:
  - Sửa CTE của view `v_bao_cao_xnt` để vật tư không phát sinh giao dịch trong kỳ sau vẫn kết chuyển đúng tồn đầu/cuối kỳ.
  - Cân bằng lại `seed-data.sql` và `seed-h2.sql`: `VT-CANON-2900` (`so_luong_da_giu_cho`: `2 -> 0` do `YC-20261020-003` đang `CHO_DUYET`); gán `ma_kho_duyet = 'KHO-TT-01'` cho `YC-20261018-015`; cân bằng số liệu `PNK-20261001-001` (`85 -> 95`), `PXK-20261018-028` và `the_kho` cho `VT-GIAY-A4` (`95 - 30 - 10 = 55`, trừ chênh lệch kiểm kê `2` còn đúng `53`).

### Nhóm 4 — Kiến trúc 5 tầng, GoF & Xử lý đồng thời (`NFR05`)
- **Chuẩn hóa 100% lớp DAM dùng JDBC thuần qua `AbstractDAM`**: Bổ sung `queryMappedList`, `queryMappedOne`, `queryInt` và loại bỏ `JdbcTemplate` pha trộn khỏi `PhieuNhapKhoDAM`, `PhieuXuatKhoDAM`, `PhienKiemKeDAM`, `BaoCaoDAM`.
- **`PhieuKhoFactory.java`**: Triển khai đúng Factory Method (`createPhieuNhap`, `createPhieuXuat` ủy quyền qua `createPhieu`).
- **`LowStockAlertObserver.java`**: Tra cứu động email Quản lý kho theo `kho.ma_quan_ly -> nhan_vien.email` và chỉ kích hoạt khi giao dịch làm giảm tồn (`XUAT_KHO`, `KIEM_KE_THIEU`).
- **`IdGenerator.java`**: Bổ sung high-water mark theo `prefix + date` bằng `ConcurrentHashMap<String, AtomicInteger>` nhằm chống trùng mã phiếu khi nhiều giao dịch đồng thời chưa commit (`NFR05`).

### Nhóm 5 — Giao diện SPA, Xuất `.xlsx`, In ấn & Barcode
- Thêm **`XlsxExportHelper.java`** (zero-dependency OOXML `.xlsx`, hỗ trợ tiếng Việt UTF-8) để xuất file Excel cho Báo cáo XNT, Báo cáo cấp phát phòng ban và Biên bản kiểm kê.
- Cập nhật `frontend/js/*.js` và `frontend/css/styles.css`:
  - Đồng bộ Sidebar và nút thao tác theo đúng RBAC.
  - Bổ sung modal phân quyền vai trò, giao diện CRUD Kho & Vị trí kho.
  - Bổ sung sửa yêu cầu nháp (`UC03`), tự chọn `maKhoDuyet` và nút hủy phiếu xuất chờ BBBG (`UC06`).
  - Bổ sung nhập giải trình chênh lệch inline (`BR28`), bắt đầu/hủy phiên kiểm kê và nút xuất Excel (`UC07`).
  - Bổ sung sinh mã vạch SVG và định dạng in PDF phiếu/báo cáo (`@media print`).

### Nhóm 6 — Hạ tầng (`infra/`), Tài liệu & Kiểm thử
- **`infra/nginx/default.conf` & `infra/scripts/gen-self-signed-cert.sh` (mới)**: Chuyển hướng HTTP `:80 -> HTTPS :443` với `TLSv1.3` và header HSTS; kèm script sinh chứng chỉ TLS tự ký phục vụ môi trường dev.
- **`infra/docker-compose.yml` & `infra/.env.example`**: Mở cổng `:443`, bổ sung dịch vụ `db-backup` chạy cron `0 2 * * *` (`NFR09`), yêu cầu bắt buộc biến môi trường `DB_PASSWORD` và `JWT_SECRET`.
- **Tài liệu & Test**: Cập nhật `backend/README.md`, `docs/ARCHITECTURE.md`; cập nhật và mở rộng 5 file kiểm thử tích hợp (`AuthAndAdminUc01Test`, `CatalogAndStockUc02Test`, `AllocationWorkflowUc03Uc04Test`, `WarehouseOpsUc05Uc06Test`, `InventoryAuditAndReportUc07Test`; `EndToEndLifecycleIntegrationTest` tiếp tục PASS).

---

## 3. Lưu ý quan trọng khi thành viên pull nhánh này

1. **Bắt buộc cập nhật lại Database (schema & seed)**:
   - Bảng `yeu_cau_cap_phat` có thêm cột `ma_kho_duyet VARCHAR(30) REFERENCES kho(ma_kho)` và view `v_bao_cao_xnt` đã thay đổi CTE.
   - Hãy chạy lại `database/schema.sql` và `database/seed-data.sql` (hoặc reset DB dev) sau khi pull.
2. **Thay đổi hành vi phân quyền (`BR02`)**:
   - Tài khoản `ROLE_ADMIN` **không còn** tạo/sửa yêu cầu cấp phát hay xem báo cáo XNT / phòng ban.
   - Tài khoản `ROLE_WAREHOUSE_MGR` **không còn** tạo trực tiếp `PNK`/`PXK`.
   - Khi test chức năng, cần đăng nhập đúng vai trò (Nhân viên phòng ban cho `UC03`, Quản lý kho cho `UC04` & báo cáo XNT/phòng ban, Thủ kho cho `UC05`/`UC06`).
3. **Thay đổi thời điểm trừ tồn khi xuất kho (BBBG 2 bước)**:
   - Tạo phiếu xuất với `xacNhanHaiBen = false` chỉ giữ phiếu ở `MOI_TAO` (YC: `DANG_CAP_PHAT`) và **chưa trừ kho**. Cần thực hiện **Xác nhận bàn giao** (`/handover`) để chuyển `DA_XAC_NHAN` và hoàn tất trừ kho.
4. **Cấu hình Docker / Nginx (`infra/`)**:
   - Tạo file `infra/.env` từ `infra/.env.example` và điền đầy đủ `DB_PASSWORD`, `JWT_SECRET` (không dùng mật khẩu mặc định trống).
   - Chạy `infra/scripts/gen-self-signed-cert.sh` để tạo chứng chỉ TLS dev nếu khởi động Nginx với cổng `:443`.

---

## 4. Kết quả kiểm thử xác minh

| Hạng mục | Lệnh kiểm tra | Kết quả |
| --- | --- | --- |
| Backend Unit & Integration Tests (Spring Boot / H2 / MockMvc) | `mvn.cmd -B -f backend/pom.xml test` | `Tests run: 11, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`) |
| Frontend JS Syntax Check | `node --check frontend/js/*.js` | `5/5` file OK, không lỗi cú pháp |

---

## 5. Ghi chú nhỏ còn lại

- Bản đối chiếu sử dụng tài liệu chuẩn đồng bộ cục bộ (`BaoCaoChuan_G8_IT3120.md`) do CLI Google Docs gặp timeout khi truy cập trực tiếp trong phiên làm việc.
- Cấu hình `infra/docker-compose.yml` và `infra/nginx/default.conf` đã được rà soát tĩnh; chưa chạy kiểm thử live container do Docker daemon trên máy hiện đang tắt.
- Quy tắc `BR35` hiện thực hiện cảnh báo theo cấu hình định mức sẵn có của hệ thống.

---

## 6. Mẫu tin nhắn thông báo nhanh cho nhóm

> Mọi người ơi, mình đã rà soát và vá các lỗi chuẩn hóa theo tài liệu IT3120 (bảo mật/RBAC `BR02` & `BR40`, luồng xuất kho BBBG 2 bước + `ma_kho_duyet`, các quy tắc `BR05`–`BR41`, view `v_bao_cao_xnt`, xuất `.xlsx`, in PDF/barcode, `TLSv1.3` + backup cron).
>
> - **Nhánh:** `fix/chuan-hoa-it3120-bao-mat-nghiep-vu` (tách riêng từ `main`, chưa merge)
> - **Chi tiết thay đổi:** xem `docs/BAO-CAO-VA-LOI-CHUAN-HOA.md`
> - **Kết quả test:** `11/11` JUnit tests PASS, `5/5` JS check OK
> - **Lưu ý khi pull:** chạy lại `schema.sql` + `seed-data.sql` (thêm cột `ma_kho_duyet`, sửa `v_bao_cao_xnt`), dùng đúng vai trò theo `BR02` khi test, và điền `DB_PASSWORD`/`JWT_SECRET` trong `infra/.env` nếu chạy Docker.
