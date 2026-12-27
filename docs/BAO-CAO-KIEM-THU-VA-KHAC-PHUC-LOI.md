# Báo cáo Kiểm thử Quy mô lớn và Khắc phục Lỗi Hệ thống G8 (IT3120)

## 1. Thông tin chung & Tổng quan Chiến dịch Kiểm thử Quy mô lớn

### 1.1. Thông tin chung

| Hạng mục | Chi tiết |
| --- | --- |
| **Dự án** | G8 – Hệ thống Quản lý Sản phẩm và Kho hàng Nội bộ (IT3120) |
| **Ngày lập báo cáo** | 27/12/2026 |
| **Commit nền (Baseline)** | `e8af276` |
| **Commit hợp nhất hiện tại (`HEAD`)** | `ab5ec55` (tổng hợp 4 nhánh kiểm thử & vá lỗi chuyên sâu) |
| **Phạm vi thay đổi (`e8af276..HEAD`)** | `44` tệp thay đổi (`6.238` dòng thêm, `353` dòng xóa) trên Backend, Frontend SPA, Hạ tầng Docker/Nginx/Scripts và Bộ kiểm thử tự động |
| **Tổng số lỗi phát hiện & khắc phục** | **42 lỗi thực tế** (`5` Critical, `19` High, `15` Medium, `3` Low) |
| **Kết quả kiểm thử tự động** | Backend Maven: **83/83 PASS** (`11` test classes); Frontend & Infra Node: **9/9 subtests PASS** + **5/5 JS syntax OK** |

### 1.2. Phương pháp kiểm thử đa tầng

Chiến dịch kiểm thử quy mô lớn được thiết kế theo 6 mũi kiểm thử độc lập, bao phủ toàn bộ bề mặt rủi ro của hệ thống:

1. **Tầng Bảo mật & Phân quyền (`Security / RBAC / Auth`)**: Kiểm tra tính toàn vẹn JWT (`alg=none`, token hết hạn, token giả mạo, `sub` rỗng), thu hồi quyền/khóa tài khoản tức thì trên token còn hạn (`SEC-02`), cưỡng chế đổi mật khẩu lần đầu (`BR40`), khóa đăng nhập 5 lần (`BR03`), chống tự khóa/xóa `ROLE_ADMIN` cuối cùng (`UC01-01`), và rà soát `GlobalExceptionHandler` chống rò rỉ stack trace (`SEC-01`).
2. **Tầng Nghiệp vụ & Động cơ Tồn kho (`UC02–UC06 / Stock Engine`)**: Kiểm tra các quy tắc danh mục lá (`BR05`), bất biến mã vật tư (`BR07`), kiểm tra tồn = 0 trước khi ngừng sử dụng (`BR09`), hạn mức cộng dồn theo tháng (`BR35`), ngày mong muốn nhận (`BR36`), điều chuyển 2 chiều (`BR25`), luồng xuất kho & BBBG 2 bước (`UC06`), và tràn số học/thứ tự khóa bảng.
3. **Tầng Kiểm thử Áp lực Đa luồng (`Concurrency & Stress Testing`)**: Dùng `ExecutorService` kết hợp `CountDownLatch` mô phỏng tranh chấp đồng thời trên `IdGenerator`, nhập kho lần đầu cùng vật tư mới, xuất kho tranh chấp tồn kho giới hạn, phê duyệt đồng thời nhiều yêu cầu/cùng một yêu cầu, đua tranh `confirmHandover` vs `cancelExport`, nhập điều chuyển `CHUYEN_KHO_DEN` đồng thời và hỗn hợp nhập/xuất liên tục nhằm chứng minh bất biến `INV-05` (`ton_kha_dung >= 0`) và `so_luong_thuc_te == SUM(the_kho)`.
4. **Tầng Kiểm kê, Báo cáo, OOXML `.xlsx` & CSV (`UC07 / Export / DB Parity`)**: Kiểm tra cưỡng chế kiểm kê mù (`Blind Count`) phía máy chủ cho `ROLE_WAREHOUSE_STAFF`, sinh chữ ký ZIP/XML hợp chuẩn OOXML (`XlsxExportHelper`), lọc ký tự điều khiển XML 1.0, chống tiêm công thức CSV (`CSV Formula Injection`), đối chiếu 100% cấu trúc & số liệu bất biến giữa PostgreSQL (`database/schema.sql`, `database/seed-data.sql`) và H2 (`schema-h2.sql`, `seed-h2.sql`).
5. **Tầng Giao diện SPA, XSS & CSP (`Frontend SPA`)**: Kiểm tra đối khớp API endpoint/method và DTO payload giữa JS và Java Controller/DTO, kiểm thử thoát chuỗi XSS (`escapeAttr`, prototype-key lookup `STATUS_META`/`ICONS`), loại bỏ hoàn toàn inline handler (`onclick`, `javascript:`), kiểm tra luồng RBAC/BR40/Blind Count và hiển thị đáp ứng trên thiết bị PDA `360px`.
6. **Tầng Hạ tầng Triển khai (`Docker / Nginx / Backup Scripts / Git EOL`)**: Kiểm tra tương thích `POSIX /bin/sh` (BusyBox `ash` trên Alpine), PowerShell 5.1 binary `pg_dump`, header bảo mật Nginx (`Content-Security-Policy`, `Permissions-Policy`), `healthcheck` giữa `backend` và `nginx`, chứng chỉ TLS tự ký kèm SAN, và chuẩn hóa ký tự xuống dòng `LF` qua `.gitattributes`.

### 1.3. Bảng so sánh số liệu Trước vs Sau Chiến dịch

| Chỉ số đo lường | Trước Chiến dịch (`e8af276`) | Sau Chiến dịch (`ab5ec55`) | Mức thay đổi |
| --- | --- | --- | --- |
| **Số lớp kiểm thử Backend (JUnit 5)** | `6` lớp | `11` lớp | `+5` lớp kiểm thử quy mô lớn |
| **Tổng số ca kiểm thử Backend** | `11` tests | `83` tests (`83` PASS, `0` FAIL) | `+72` tests (`+654,5%`) |
| **Bài kiểm thử Stress Đa luồng** | `0` bài | `8` bài (`ConcurrencyAndStressTest`, lên tới `32` luồng) | `+8` bài |
| **Kiểm thử tự động Frontend & Infra** | Chỉ `node --check` (`5` file JS) | `9/9` subtests (`frontend/test-spa.mjs`) + `5/5` `node --check` | `+9` subtests tự động hóa |
| **Lỗi thực tế đã phát hiện & vá triệt để** | `—` | **42 lỗi** (`5` Critical, `19` High, `15` Medium, `3` Low) | `100%` có test hồi quy chứng minh |
| **Độ phủ đối soát Schema/Seed PG ↔ H2** | Kiểm tra thủ công | Tự động đối soát `23` bảng, `2` view, `10` chỉ mục & toán học seed | `100%` tự động hóa |

---

## 2. Danh mục Tổng hợp 42 Lỗi Phát hiện & Khắc phục

### 2.1. Nhóm 1 — Bảo mật, Quản trị Hệ thống (`UC01`) và Danh mục (`UC02`) — 10 lỗi

| Mã lỗi | Mức độ | Quy tắc (BR/INV/NFR) | Tệp bị ảnh hưởng | Nguyên nhân gốc rễ (Root Cause) | Giải pháp khắc phục | Test kiểm chứng |
| --- | --- | --- | --- | --- | --- | --- |
| `SEC-01` | High | CWE-209 / HTTP | `backend/.../foundation/GlobalExceptionHandler.java` | `handleGeneric` trả nguyên `ex.getMessage()` trong HTTP `500`; thiếu handler cho `400`/`404`/`405`/`415` khiến lỗi định tuyến/tham số rơi vào `500`; `handleConstraintViolation` lộ thông điệp thô. | Trả thông điệp `500` an toàn chung, chuẩn hóa thông điệp vi phạm ràng buộc và bổ sung handler riêng cho `400`, `404`, `405`, `415`. | `SecurityAndUc01ScaleTest#globalExceptionHandlerReturnsProperHttpCodesWithoutLeaks` |
| `SEC-02` | High | `BR02` | `backend/.../pa/security/JwtAuthenticationFilter.java` | Principal sau xác thực dùng danh sách `roles`/`permissions` cũ trích từ payload JWT thay vì CSDL, khiến việc thu hồi vai trò hoặc đổi quyền không có hiệu lực cho tới khi token hết hạn. | Tải lại trực tiếp `roles` & `permissions` từ DB qua `taiKhoanDAM.findRolesByUsername` và `findPermissionsByUsername` ở mỗi request. | `SecurityAndUc01ScaleTest#revokedRoleAndLockedAccountImmediatelyTakeEffectOnExistingJwt` |
| `SEC-03` | Medium | `BR40` / JWT | `backend/.../pa/security/JwtService.java`, `JwtAuthenticationFilter.java` | `JwtService.isTokenValid` cho phép `sub` rỗng, constructor thiếu kiểm tra secret null/rỗng; filter chặn cả `/api/v1/auth/login` khi tài khoản `batBuocDoiMk=true` gửi kèm Bearer header cũ và dùng `getRequestURI()` thô. | Bổ sung kiểm tra secret & `sub` không rỗng trong `JwtService`; dùng fallback `getServletPath()` và cho phép `/api/v1/auth/login` trước khi đổi mật khẩu. | `SecurityAndUc01ScaleTest#tamperedExpiredAndAlgNoneJwtTokensAreRejected`, `br40ForcedPasswordChangeBlocksBusinessApisAndValidatesRules` |
| `UC01-01` | High | `BR02` | `backend/.../pd/quantri/QuanTriService.java`, `dm/dam/TaiKhoanDAM.java` | Admin có thể tự khóa/vô hiệu hóa tài khoản của chính mình hoặc gỡ `ROLE_ADMIN` khỏi chính mình / tài khoản `ROLE_ADMIN` hoạt động cuối cùng, gây mất quyền quản trị vĩnh viễn. | Bổ sung `TaiKhoanDAM.countActiveUsersWithRoleExcluding` và chặn tự khóa, tự gỡ `ROLE_ADMIN` cũng như khóa/gỡ vai trò của `ROLE_ADMIN` cuối cùng. | `SecurityAndUc01ScaleTest#preventSelfLockoutAndRemovingLastAdminRole` |
| `UC01-02` | High | `BR39` / `BR30` | `backend/.../dm/dam/NhanVienDAM.java`, `pd/quantri/QuanTriService.java` | `existsByEmail` so sánh phân biệt hoa/thường (`email = ?`); `maPhongBan` toàn khoảng trắng (`"  "`) truyền thẳng vào SQL gây lỗi FK thay vì `NULL`; `trangThai` không hợp lệ lọt xuống SQL `CHECK` (`409`) thay vì `422`. | Đổi `existsByEmail` sang `LOWER(TRIM(email))`, chuẩn hóa chuỗi trắng của `maPhongBan`/trường tùy chọn thành `null`, và kiểm tra tập giá trị `trangThai` hợp lệ tại `QuanTriService`. | `SecurityAndUc01ScaleTest#employeeValidationCaseInsensitiveEmailBr39AndBlankDeptFk`, `departmentValidationAndBr30Br31Enforcement` |
| `UC01-03` | Medium | `UC01` / `BR01` | `backend/.../pd/quantri/QuanTriService.java` | Danh sách vai trò trùng lặp trong `createUser`/`updateUserRoles` gây lỗi trùng PK trên `tai_khoan_vai_tro`; mật khẩu tùy chọn `< 6` ký tự vẫn được chấp nhận khi tạo/đặt lại; ID trên path không được `trim()`. | Thêm `normalizeAndValidateRoles` (trim + khử trùng), `resolvePasswordOrDefault` (tối thiểu 6 ký tự khi nhập tay), và `trim()` nhất quán ID đầu vào. | `SecurityAndUc01ScaleTest#userCreationRoleDeduplicationAndWeakPasswordRejection` |
| `UC02-01` | High | `BR07` / `BR09` | `backend/.../pd/danhmuc/DanhMucVatTuService.java` | `PUT /api/v1/catalog/items/{maVt}` bỏ qua `BR09` (cho phép đặt `NGUNG_SU_DUNG` khi còn tồn > 0 hoặc gán tay `TAM_KHOA_KIEM_KE`) và bỏ qua `maVt` lệch trong body (`BR07`); `createItem` cũng cho phép `TAM_KHOA_KIEM_KE`. | Cưỡng chế bất biến mã `BR07` trên `updateItem`, chặn gán tay `TAM_KHOA_KIEM_KE` ở tạo/sửa, và dùng chung `validateItemStatusTransition` (`BR09` tổng tồn = 0) cho cả `PUT` lẫn `PATCH`. | `CatalogAndUc02ScaleTest#itemUpdateEnforcesBr07ImmutableCodeAndBr09StockCheck`, `itemCreationValidationBr04Br05AndTamKhoaGuard` |
| `UC02-02` | High | `BR05` | `backend/.../pd/danhmuc/DanhMucVatTuService.java` | `createCategory` và `updateCategory` không kiểm tra liệu `parentId` đã có vật tư (`vat_tu`) hay chưa, dẫn đến danh mục lá đang chứa vật tư bị biến thành danh mục cha (vi phạm `BR05`). | Bổ sung `validateParentHasNoItems(parentId)` trong cả `createCategory` và `updateCategory` (trả `409 Conflict`). | `CatalogAndUc02ScaleTest#categoryLeafInvariantBr05PreventsSubcategoryUnderCategoryWithItems` |
| `UC02-03` | Medium | Security / SQL | `backend/.../dm/dam/VatTuDAM.java` | `VatTuDAM.search` nội suy trực tiếp `q` vào `LIKE` mà không escape `%`, `_`, `\`, cho phép truy vấn ký tự đại diện (`q=%`) khớp toàn bộ bảng vật tư. | Escape `\`, `%`, `_` và dùng `LIKE ? ESCAPE '\'` trên `ma_vt` và `ten_vt`. | `CatalogAndUc02ScaleTest#itemSearchFilteringAndSqlLikeWildcardEscaping` |
| `UC02-04` | Medium | FK / Data Integrity | `backend/.../pd/danhmuc/DanhMucVatTuService.java`, `dm/dam/KhoDAM.java` | `createWarehouse`/`updateWarehouse` không kiểm tra sự tồn tại của `maQuanLy` trong `nhan_vien` (lỗi FK `409` thay vì `404`); `KhoDAM.isReferenced` bỏ sót bảng `the_kho`; `updateLocation` không kiểm tra lệch `maViTri` và path ID chưa được `trim()`. | Kiểm tra `maQuanLy` qua `NhanVienDAM`, bổ sung kiểm tra tham chiếu `the_kho` trong `KhoDAM`, đối chiếu `maViTri` ở `updateLocation` và chuẩn hóa `trim()` mọi ID. | `CatalogAndUc02ScaleTest#warehouseCrudManagerFkValidationAndDeleteGuards`, `warehouseFourLevelLocationCrudAndUniqueness`, `categoryAndItemWhitespaceTrimmingConsistency` |

### 2.2. Nhóm 2 — Cấp phát, Vận hành Kho (`UC03–UC06`), Động cơ Tồn kho & Đa luồng — 9 lỗi

| Mã lỗi | Mức độ | Quy tắc (BR/INV/NFR) | Tệp bị ảnh hưởng | Nguyên nhân gốc rễ (Root Cause) | Giải pháp khắc phục | Test kiểm chứng |
| --- | --- | --- | --- | --- | --- | --- |
| `CONC-01` | Critical | `BR18` / `NFR05` | `backend/.../pd/danhmuc/TonKhoServiceImpl.java`, `dm/dam/TonKhoDAM.java` | `congTonKho` lần đầu cho cặp `(maKho, maVt)` chưa tồn tại thiếu khóa tuần tự hóa trên bản ghi cha, dễ gây xung đột PK khi nhiều luồng nhập cùng lúc; thiếu chặn tràn `int` (`soLuong * 2`, `soLuongThucTe + soLuong`) và kiểm tra khóa đầu vào rỗng. | Thêm `TonKhoDAM.lockVatTuForStockInit` (`SELECT ma_vt FROM vat_tu WHERE ma_vt = ? FOR UPDATE`) trước khi khởi tạo dòng `ton_kho`, bổ sung kiểm tra tràn số nguyên và khóa rỗng. | `ConcurrencyAndStressTest#concurrentFirstTimeImports_sameNewItem_zeroPkCollisionsAndExactBalance`, `AllocationAndOpsScaleTest#stockEngine_negativeZeroGuardsOverflowAndTheKhoAppendOnly` |
| `CONC-02` | Critical | `BR21` / `BR24` / `INV-05` | `backend/.../pd/vanhanhkho/XuatKhoService.java`, `dm/dam/PhieuXuatKhoDAM.java` | `createExport` (`CAP_PHAT_NOI_BO`), `confirmHandover` và `cancelExport` đọc `yeu_cau_cap_phat` / `phieu_xuat_kho` không có `FOR UPDATE`, dẫn tới khả năng tạo trùng `PXK`, trừ tồn 2 lần khi xác nhận bàn giao hoặc đua tranh bàn giao vs hủy; xuất nhiều vật tư thiếu thứ tự khóa. | Bổ sung `PhieuXuatKhoDAM.findYeuCauInfoForUpdate` & `findForUpdate`, kiểm tra `hasActiveExportForYeuCau` trước khi kiểm tra trạng thái (trả `409`), và sắp xếp dòng theo `maVt` trước khi khóa `ton_kho`. | `ConcurrencyAndStressTest#concurrentHandoverAndCancelRace_exactlyOneWinsNoDoubleDeduction`, `concurrentExports_competingForLimitedStock_zeroOversellAndExactLedger` |
| `CONC-03` | Critical | `UC04` / `BR21` / `INV-05` | `backend/.../pd/capphat/YeuCauCapPhatService.java`, `dm/dam/YeuCauCapPhatDAM.java` | `updateRequest`, `submitRequest`, `cancelRequest` và `decideRequest` không khóa `FOR UPDATE` trên `yeu_cau_cap_phat`, cho phép phê duyệt trùng hoặc giữ chỗ 2 lần; giữ chỗ nhiều vật tư chưa sắp thứ tự `maVt`. | Thêm `YeuCauCapPhatDAM.findForUpdate` tại tất cả thao tác đổi trạng thái và sắp xếp dòng theo `maVt` trước khi gọi `giuCho`. | `ConcurrencyAndStressTest#concurrentDoubleApprovalOnSameRequest_onlyOneWinsZeroDoubleReservation`, `concurrentApprovals_competingForSameLimitedStock_zeroOverReservation` |
| `UC05-01` | High | `BR25` | `backend/.../pd/vanhanhkho/NhapKhoService.java`, `dm/dam/PhieuNhapKhoDAM.java` | Các lệnh nhập `CHUYEN_KHO_DEN` đồng thời có thể đọc `findPendingTransferQuantity` cùng lúc và nhập vượt quá tổng lượng đã xuất `CHUYEN_KHO_DI`; thiếu kiểm tra request null/rỗng và thứ tự khóa `maVt`. | Bổ sung `PhieuNhapKhoDAM.lockTransferExportsForUpdate` (`FOR UPDATE` trên các phiếu `CHUYEN_KHO_DI` tương ứng), kiểm tra đầu vào null/rỗng và sắp xếp `maVt` khi gọi `congTonKho`. | `ConcurrencyAndStressTest#concurrentTwoWayTransferImports_enforcesBr25ZeroOverReceipt`, `AllocationAndOpsScaleTest#uc05_twoWayTransferPartialReceiptsAndExcessRejection_br25` |
| `UC06-01` | High | `BR23` / `BR27` / `BR02` / `UC06 E4` | `backend/.../pd/vanhanhkho/XuatKhoService.java` | `cancelExport` chưa kiểm tra `isKhoLocked`; `createExport` thiếu kiểm tra khóa kiểm kê kho nhận (`isKhoLocked(maKhoNhan)`) ở `CHUYEN_KHO_DI`, cho phép lệch `maPhongBanNhan` hoặc dùng chéo `maYeuCau`/`maPhongBanNhan` sai lý do, nhận `soLuongDuyet` âm; `confirmHandover` thiếu kiểm tra rõ lý do `CAP_PHAT_NOI_BO`. | Bổ sung `isKhoLocked` ở `cancelExport` và kho nhận `CHUYEN_KHO_DI`, siết khớp phòng ban & cô lập tham số theo lý do xuất, từ chối `soLuongDuyet` âm. | `AllocationAndOpsScaleTest#uc06_chuyenKhoDi_destinationWarehouseValidationAndAuditLock`, `uc06_handoverAndCancelRbacAndAuditLockAndWrongDeptGuards`, `uc06_allExportReasonsXConfirmTwoWayMatrix_neverDoubleDeductsOrCorrupts` |
| `UC03-01` | High | `BR35` | `backend/.../pd/capphat/YeuCauCapPhatService.java`, `dm/dam/YeuCauCapPhatDAM.java` | `evaluateQuotaWarning` chỉ kiểm tra `hanMuc <= 0`, hoàn toàn chưa cộng dồn tổng số lượng đã yêu cầu trong tháng của phòng ban so với `hanMucKy`. | Bổ sung `YeuCauCapPhatDAM.sumRequestedQtyThisMonthByDept` và so sánh `(existingMonthlyQty + currentRequestQty) > hanMucKy`. | `AllocationAndOpsScaleTest#uc03_cumulativeQuotaWarningAndUpdateJustificationPreservation_br35` |
| `UC03-02` | High | `BR36` / `INV-01` / `UC03` | `backend/.../pd/capphat/YeuCauCapPhatService.java` | `updateRequest` bỏ qua kiểm tra phòng ban `HOAT_DONG` và làm mất `giaiTrinhVuotHanMuc`; `submitRequest` không kiểm tra lại trạng thái phòng ban, `ngayMongMuonNhan >= today` (`BR36`), danh sách vật tư không rỗng (`INV-01`), vật tư `DANG_SU_DUNG` và `canhBaoHanMuc`. | Thực thi đầy đủ các kiểm tra ở cả `updateRequest` & `submitRequest` và bảo toàn `[Giải trình hạn mức: ...]` qua `appendQuotaJustification`. | `AllocationAndOpsScaleTest#uc03_inactiveDepartmentRejectedOnCreateUpdateAndSubmit`, `uc03_submitDraftRevalidatesPastDateBr36AndInactiveItem` |
| `UC04-01` | High | `UC04` / `INV-02` / `BR21` | `backend/.../pd/capphat/YeuCauCapPhatService.java` | `decideRequest` âm thầm ghi đè khi `body.getItems()` trùng `maVt` và âm thầm bỏ qua `maVt` không thuộc yêu cầu hoặc `soLuongDuyet < 0`. | Từ chối `maVt` rỗng, trùng lặp, không tồn tại trong phiếu hoặc `soLuongDuyet < 0` bằng `BusinessException` (`422`). | `AllocationAndOpsScaleTest#uc04_decideRequestRejectsDuplicateUnknownNegativeItemsAndLockedWarehouse` |
| `UC04-02` | Medium | `UC04` | `backend/.../hci/controller/YeuCauCapPhatController.java`, `pd/capphat/YeuCauCapPhatService.java` | `listPendingApprovals` gán cứng `DEFAULT_WAREHOUSE = "KHO-TT-01"`, khiến quản lý chi nhánh không lọc được theo kho của mình. | Bổ sung tham số tùy chọn `@RequestParam(required = false) String maKho` kèm xác thực tồn tại kho trong `KhoDAM` (vẫn tương thích ngược khi bỏ trống). | `AllocationAndOpsScaleTest#uc04_listPendingApprovalsRespectsOptionalMaKhoAndRbac` |

### 2.3. Nhóm 3 — Kiểm kê Kho (`UC07`), Báo cáo, Xuất `.xlsx`/CSV & Toàn vẹn CSDL — 7 lỗi

| Mã lỗi | Mức độ | Quy tắc (BR/INV/NFR) | Tệp bị ảnh hưởng | Nguyên nhân gốc rễ (Root Cause) | Giải pháp khắc phục | Test kiểm chứng |
| --- | --- | --- | --- | --- | --- | --- |
| `UC07-01` | High | `UC07 F5.3` / Security | `backend/.../pd/kiemkebaocao/KiemKeService.java` | `getAuditDetail` tin cậy tham số `?blind=false` (và mặc định controller là `false`), cho phép `ROLE_WAREHOUSE_STAFF` xem trước `soLuongSoSach`, `chenhLech`, `loaiChenhLech` khi phiên đang `DANG_KIEM_DEM`. | Cưỡng chế phía server `effectiveBlind = blind || isStaffOnly` bất cứ khi nào người gọi chỉ có `ROLE_WAREHOUSE_STAFF` (không có `ROLE_WAREHOUSE_MGR`) trong trạng thái `DANG_KIEM_DEM`. | `AuditReportsAndDbIntegrityTest#blindCountEnforcement_warehouseStaffCannotBypassWithBlindFalse` |
| `UC07-02` | Medium | `UC07` / `BR28` | `backend/.../pd/kiemkebaocao/KiemKeService.java` | `submitCounts` và `updateExplanations` cho phép trùng `maVt` (âm thầm ghi đè dòng trước); `submitCounts` không chuẩn hóa `lyDoChenhLech` toàn khoảng trắng; `createAudit` chưa `trim()` và kiểm tra độ dài `phamVi` (`<= 255`). | Từ chối `maVt` trùng/rỗng/lạ và số lượng âm (`400` `BusinessException`); chuẩn hóa lý do trắng thành `null`; xác thực `maKho` và `phamVi.length() <= 255` ở `createAudit`. | `AuditReportsAndDbIntegrityTest#submitCountsAndExplanations_rejectsDuplicatesInvalidInputsAndWhitespaceReasons` |
| `UC07-03` | Medium | `UC07` / Stock Safety | `backend/.../pd/kiemkebaocao/KiemKeService.java` | `approveAudit` gán mặc định `0` nếu `soLuongThucTe` hoặc `soLuongSoSach` bị `null`, tiềm ẩn nguy cơ xóa sạch tồn kho khi có dòng chưa nhập số lượng. | Bổ sung kiểm tra `null` rõ ràng và ném `BusinessException` trước khi tính chênh lệch hoặc cân bằng kho. | `AuditReportsAndDbIntegrityTest#approveAudit_exactMatchGeneratesZeroPcbAndUnlocksWarehouse`, `approveAudit_dualSurplusAndShortageGeneratesTwoDistinctPcbCodes` |
| `XLSX-01` | High | `NFR` / OOXML | `backend/.../foundation/XlsxExportHelper.java` | `escapeXml` không loại bỏ ký tự điều khiển bất hợp lệ trong XML 1.0 (`\u0000`–`\u001F` trừ `\t\n\r`) gây hỏng tệp `.xlsx`; `sanitizeSheetName` giữ lại dấu `'` ở đầu/cuối; `worksheetXml` thiếu chặn dòng `null` và số không hữu hạn (`NaN`/`Infinity`). | Thêm `stripInvalidXmlChars` vào `escapeXml` và `sanitizeSheetName`, cắt dấu `'` ở đầu/cuối tên sheet, bỏ qua dòng `null`, và kiểm tra `Double.isFinite` cho ô số. | `AuditReportsAndDbIntegrityTest#xlsxHelper_validatesZipEntriesXmlWellFormednessAndVietnameseUnicode`, `xlsxHelper_stripsControlCharsEscapesXmlSupportsWideColumnsAndLargeDatasets` |
| `XLSX-02` | Medium | Security / CSV Injection | `backend/.../foundation/XlsxExportHelper.java`, `KiemKeService.java`, `BaoCaoService.java` | `csvEscape` ở `KiemKeService` và `BaoCaoService` không vô hiệu hóa ký tự kích hoạt công thức Excel (`=`, `+`, `-`, `@`, `\t`, `\r`), và `KiemKeService` ép kiểu `Number` thành chuỗi trước khi escape. | Tạo hàm dùng chung `XlsxExportHelper.escapeCsvCell` thêm tiền tố `'` trước ký tự công thức (kể cả sau khoảng trắng đầu chuỗi) và giữ nguyên định dạng số thuần cho kiểu `Number` khi xuất CSV kiểm kê. | `AuditReportsAndDbIntegrityTest#csvExport_neutralizesFormulaInjectionAcrossAuditXntAndDeptReports` |
| `RPT-01` | Medium | `BR41` / `INV-07` | `backend/.../hci/controller/KiemKeBaoCaoController.java`, `pd/kiemkebaocao/BaoCaoService.java`, `dm/dam/BaoCaoDAM.java` | `/reports/xnt` và `/reports/xnt/export` thiếu lọc theo khoảng ngày `tuNgay`/`denNgay` và trả `422` thay vì `400` khi tham số kỳ/định dạng/ngày không hợp lệ. | Bổ sung `tuNgay`/`denNgay` và `BaoCaoDAM.findXntByDateRange` (bảo toàn `tongTonCuoi = tongTonDau + tongNhap - tongXuat` và kết chuyển kỳ không phát sinh), trả HTTP `400` (`HttpStatus.BAD_REQUEST`) khi khoảng ngày đảo ngược hoặc tham số sai. | `AuditReportsAndDbIntegrityTest#xntReport_dateRangeFilterAndSingleVsAllWarehouses`, `xntReport_zeroActivityPeriodCarriesForwardOpeningToClosing`, `xntReport_invertedDateRangeAndInvalidInputsReturn400` |
| `DB-01` | Medium | Data Integrity / HTTP | `backend/.../dm/dam/AbstractDAM.java` | `AbstractDAM` bọc lỗi ràng buộc SQL (`SQLState 23*`) vào `IllegalStateException` (HTTP `500` kèm câu SQL thô) thay vì `DataIntegrityViolationException`, bỏ qua cơ chế trả `409` của `GlobalExceptionHandler`. | Thêm `translateSqlException` ánh xạ `SQLState` bắt đầu bằng `"23"` sang `DataIntegrityViolationException`. | `AuditReportsAndDbIntegrityTest#abstractDam_sqlConstraintViolationTranslatesToDataIntegrityViolationAndNoLeak` |

### 2.4. Nhóm 4 — Giao diện Frontend Web SPA, XSS/CSP & Hạ tầng Triển khai — 16 lỗi

| Mã lỗi | Mức độ | Quy tắc (BR/INV/NFR) | Tệp bị ảnh hưởng | Nguyên nhân gốc rễ (Root Cause) | Giải pháp khắc phục | Test kiểm chứng |
| --- | --- | --- | --- | --- | --- | --- |
| `FE-01` | Critical | `UC07` Blind Count | `frontend/js/pages-ops.js` | `ROLE_WAREHOUSE_STAFF` vẫn thấy nút `Chi tiết` không ẩn số liệu ở trạng thái `DANG_KIEM_DEM` và `openAuditModal` không ép `blind=true` cho người không phải quản lý, làm lộ `soLuongSoSach` & `chenhLech`. | Ẩn nút `Chi tiết` trong `DANG_KIEM_DEM` khi `!isMgr`, cưỡng chế `useBlindQuery` / `blindMode` trong `openAuditModal`, và kiểm tra số nguyên không âm ở `aud-save-counts`. | `frontend/test-spa.mjs` #8 |
| `FE-02` | High | `BR28` / `UC07` | `frontend/js/pages-ops.js` | `aud-approve` luôn gọi `PATCH /explanations` kể cả khi `audit.items` rỗng (gây lỗi `@NotEmpty` `400`), và `aud-save-counts` biến ô nhập trống thành `0`. | Chặn thao tác khi danh sách mục rỗng ở `aud-save-counts`, `aud-save-reasons`, `aud-approve`, và chỉ chấp nhận số khi `rawQty !== '' && Number.isFinite(qty) && qty >= 0`. | `frontend/test-spa.mjs` #1, `node --check` |
| `FE-03` | High | `BR35` / `BR36` / `UC03` | `frontend/js/pages-core.js` | `openRequestFormModal` thiếu ô nhập `giaiTrinhVuotHanMuc`, bỏ qua `saved.canhBaoHanMuc` khi phản hồi, `openRequestDetailModal` thiếu banner `canhBaoHanMuc`, và ngày `today`/`tomorrow` dùng `toISOString()` UTC (lệch 1 ngày ở UTC+7 trước 07:00). | Bổ sung trường nhập & payload `giaiTrinhVuotHanMuc`, hiển thị toast & banner cảnh báo `canhBaoHanMuc`, ẩn bộ lọc `maPhongBan` khi chỉ có `DEPT_STAFF`, và thêm hàm `localIsoDate()`. | `frontend/test-spa.mjs` #3 |
| `FE-04` | High | `BR40` | `frontend/js/app.js` | `enterApp()` vẽ dashboard trước khi đổi mật khẩu dù `batBuocDoiMk=true`, `navigate()` và phím tắt `Alt+P`/`/` vượt qua modal khóa bắt buộc, và modal đổi mật khẩu thiếu nút đăng xuất. | Khóa `navigate()` & phím tắt khi `state.user.batBuocDoiMk` bật, trì hoãn vẽ dashboard tới khi đổi mật khẩu xong, thêm nút `Đăng xuất` và kiểm tra mật khẩu mới khác mật khẩu cũ. | `frontend/test-spa.mjs` #8 |
| `FE-05` | Medium | `BR14` / `UC05` / `UC06` | `frontend/js/pages-ops.js` | `CHUYEN_KHO_DI` / `CHUYEN_KHO_DEN` thiếu kiểm tra trùng kho nguồn-đích phía client; `pxk-sign-wrap` vẫn hiển thị ngoài lý do `CAP_PHAT_NOI_BO`; đổi `ycSel` cập nhật `khoSel` nhưng không làm mới tùy chọn `.pxk-loc`. | Thêm kiểm tra khác kho nguồn/đích, ẩn và bỏ tick `pxk-sign-wrap` khi `lyDoXuat !== 'CAP_PHAT_NOI_BO'`, và đồng bộ làm mới `.pxk-loc` khi `ycSel` đổi kho. | `frontend/test-spa.mjs` #8 |
| `FE-06` | Medium | `BR02` / RBAC | `frontend/js/pages-ops.js` | `renderPdaMode` luôn gọi `Api.getAudits()` (gây `403` cho `ROLE_ADMIN`/`ROLE_DEPT_STAFF`) và hiển thị nút `imports`/`exports` không phân biệt vai trò. | Rào gọi `Api.getAudits()` và hiển thị nút `imports`, `exports`, `audits` theo quyền `canImport`, `canExport`, `canAudit`. | `frontend/test-spa.mjs` #8 |
| `FE-07` | Medium | API / Export | `frontend/js/api.js` | `downloadFile` ưu tiên `filename=` trước chuẩn RFC 5987 `filename*=UTF-8''...`, có thể văng `URIError` nếu chuỗi `%` hỏng, thiếu làm sạch ký tự tên tệp và thiếu `try/catch` lỗi mạng. | Bổ sung `parseContentDispositionFilename` ưu tiên `filename*=`, `decodeURIComponent` an toàn, loại bỏ ký tự tên tệp nguy hiểm và bọc `try/catch` mạng. | `frontend/test-spa.mjs` #4 |
| `FE-08` | Low | DTO Parity | `frontend/js/pages-core.js` | `createUser` gửi dư trường `batBuocDoiMk: true` không có trong `CreateUserRequest`; `catMap` dùng plain object `{}` dễ đụng prototype key; `openLocModal` thiếu fallback `w.viTriKho`. | Bỏ `batBuocDoiMk` khỏi `createUser`, chuyển `catMap` sang `Map`, và thống nhất `w.locations || w.viTriKho || []`. | `frontend/test-spa.mjs` #3, #6 |
| `FE-09` | Low | UI / Print / PDA `360px` | `frontend/css/styles.css`, `frontend/index.html`, `frontend/js/app.js` | Thu gọn sidebar desktop dùng `.hidden` (`!important`), CSS in cắt `.modal-card` ở `90vh`, và `.dropdown-notif` (`340px`) / `.toast-container` / `.filter-bar` tràn khung hình PDA `360px`. | Dùng `.sidebar-collapsed` cho `>=769px`, sửa `@media print` cho modal, thêm `@media (max-width: 480px)` responsive và bổ sung `aria-label`/`aria-labelledby`. | `frontend/test-spa.mjs` #7 |
| `XSS-01` | High | Security / CSP | `frontend/js/ui.js` | Tra cứu `STATUS_META[code]` / `ICONS[name]` dễ bị prototype-key lookup (`__proto__`/`constructor`/`toString`); `escapeAttr` chưa thoát dấu backtick `` ` ``; `printDocument` dùng inline `onclick="window.print()"`. | Dùng `Object.prototype.hasOwnProperty.call`, thoát ký tự backtick trong `escapeAttr`, và gắn listener `wms-print-btn` qua JS (xóa inline `onclick`). | `frontend/test-spa.mjs` #5, #6 |
| `INFRA-01` | Critical | `NFR09` / Backup | `infra/scripts/backup-db.sh` | Dùng `#!/usr/bin/env bash`, `set -euo pipefail`, `${BASH_SOURCE[0]}` và xuống dòng `CRLF` trong khi `docker-compose.yml` chạy bằng `/bin/sh` trong `postgres:16-alpine` (BusyBox `ash`), gây lỗi ngay khi thực thi. | Viết lại hoàn toàn theo POSIX `#!/bin/sh` (`set -eu`, `dirname -- "$0"`, ghi qua tệp `.tmp` + `gzip -f`) với xuống dòng `LF`. | `frontend/test-spa.mjs` #9 |
| `INFRA-02` | High | `NFR07` / Nginx CSP | `infra/nginx/default.conf` | Thiếu header `Content-Security-Policy` và `Permissions-Policy`. | Bổ sung `Content-Security-Policy` chặt chẽ (`script-src 'self'`, `object-src 'none'`, `frame-ancestors 'self'`) và `Permissions-Policy`. | `frontend/test-spa.mjs` #9 |
| `INFRA-03` | Medium | Deployment / Health | `infra/docker-compose.yml`, `backend/Dockerfile` | Dịch vụ `backend` và `nginx` thiếu `healthcheck` (`nginx` khởi động trước khi `backend` sẵn sàng); `Dockerfile` thiếu `HEALTHCHECK`. | Thêm `healthcheck` cho `backend` (`/api/v1/health`) và `nginx`, nối `depends_on` `condition: service_healthy`, gộp `COPY --chown=wms:wms`, thêm `HEALTHCHECK` trong `Dockerfile`. | `frontend/test-spa.mjs` #9 |
| `INFRA-04` | High | `NFR09` / Windows Backup | `infra/scripts/backup-db.ps1` | Dùng `-AsByteStream` (không hỗ trợ trên Windows PowerShell 5.1) và pipe luồng nhị phân `pg_dump -Fc` qua pipeline văn bản (làm hỏng tệp `.dump`), lại không kiểm tra `$LASTEXITCODE`. | Trong chế độ Docker xuất `pg_dump -f /tmp/...` + `docker cp` + dọn dẹp trong `finally`, kiểm tra `$LASTEXITCODE` cho mọi lệnh `pg_dump` / `docker`. | `frontend/test-spa.mjs` #9 |
| `INFRA-05` | Low | TLS / Scripts | `infra/scripts/gen-self-signed-cert.sh` | Xuống dòng `CRLF`, dùng `BASH_SOURCE`, thiếu SAN (`DNS:localhost,IP:127.0.0.1`) và thiếu `chmod 600` cho `server.key`. | Chuyển sang POSIX `#!/bin/sh` (`LF`), bổ sung `-addext "subjectAltName=DNS:localhost,IP:127.0.0.1"` và phân quyền `chmod 600`/`644`. | `frontend/test-spa.mjs` #9 |
| `INFRA-06` | Medium | Cross-Platform Git EOL | `.gitattributes`, `infra/scripts/*.sh` | Trên Windows có `core.autocrlf=true`, khi checkout/merge dễ tự động chuyển `.sh` sang `CRLF`, làm gãy thực thi trong container Alpine Linux. | Thêm `.gitattributes` (`* text=auto`, `*.sh text eol=lf`), chuẩn hóa lại toàn bộ `infra/scripts/*.sh` sang `LF` và khóa kiểm tra `.gitattributes` trong `test-spa.mjs`. | `frontend/test-spa.mjs` #9 |

---

## 3. Chi tiết Thay đổi Mã nguồn theo Tầng Kiến trúc

Theo kiến trúc 5 tầng của dự án (`pa`, `foundation`, `hci`, `pd`, `dm`) cùng lớp `frontend` và `infra`:

### 3.1. Backend — Tầng `pa`, `foundation`, `hci`

- **`pa/security/JwtService.java`** & **`pa/security/JwtAuthenticationFilter.java`**: Chặn khóa bí mật rỗng/null, bắt buộc claim `sub` khác rỗng khi xác thực token, dùng `getServletPath()` dự phòng, cho phép `/api/v1/auth/login` khi tài khoản cần đổi mật khẩu, và truy vấn lại `roles`/`permissions` trực tiếp từ DB trên mỗi request (`SEC-02`, `SEC-03`).
- **`foundation/GlobalExceptionHandler.java`**: Bổ sung handler chuẩn cho `400`, `404`, `405`, `415`, ẩn thông điệp ngoại lệ hệ thống ở `500`, chuẩn hóa thông điệp `ConstraintViolationException` (`SEC-01`).
- **`foundation/XlsxExportHelper.java`**: Bổ sung `stripInvalidXmlChars`, cắt dấu `'` đầu/cuối tên sheet, bỏ qua dòng `null`, kiểm tra `Double.isFinite` (`XLSX-01`), và cung cấp `escapeCsvCell` chống CSV Formula Injection dùng chung (`XLSX-02`).
- **`hci/controller/KiemKeBaoCaoController.java`** & **`hci/controller/YeuCauCapPhatController.java`**: Thêm bộ lọc tùy chọn `tuNgay`/`denNgay` cho API báo cáo XNT & xuất tệp (`RPT-01`), và thêm `@RequestParam(required = false) String maKho` cho `listPendingApprovals` (`UC04-02`).

### 3.2. Backend — Tầng `pd` (Nghiệp vụ)

- **`pd/quantri/QuanTriService.java`**: Ngăn tự khóa hoặc gỡ `ROLE_ADMIN` cuối cùng (`UC01-01`), chuẩn hóa `maPhongBan`/chuỗi rỗng thành `null`, xác thực `trangThai` nhân viên/phòng ban (`UC01-02`), khử trùng lặp vai trò và kiểm tra độ dài mật khẩu tối thiểu 6 ký tự (`UC01-03`).
- **`pd/danhmuc/DanhMucVatTuService.java`** & **`pd/danhmuc/TonKhoServiceImpl.java`**: Cưỡng chế `BR05` (cha chưa có vật tư), `BR07` (bất biến mã), `BR09` (tổng tồn = 0 khi ngừng sử dụng), chặn gán tay `TAM_KHOA_KIEM_KE`, kiểm tra tồn tại `maQuanLy` và đồng bộ `trim()` ID (`UC02-01`..`UC02-04`); trong `TonKhoServiceImpl`, khóa bản ghi `vat_tu` khi khởi tạo tồn kho lần đầu và chặn tràn số `int` (`CONC-01`).
- **`pd/capphat/YeuCauCapPhatService.java`**: Áp dụng `findForUpdate` ở mọi thao tác đổi trạng thái (`CONC-03`), sắp xếp `maVt` trước khi giữ chỗ, tính hạn mức cộng dồn tháng `BR35` (`UC03-01`), xác thực lại trạng thái phòng ban/vật tư/`BR36` khi cập nhật & gửi duyệt (`UC03-02`), chặn dòng trùng/lạ/âm khi phê duyệt (`UC04-01`), và hỗ trợ lọc theo `maKho` (`UC04-02`).
- **`pd/vanhanhkho/NhapKhoService.java`** & **`pd/vanhanhkho/XuatKhoService.java`**: Khóa dòng xuất điều chuyển (`lockTransferExportsForUpdate`) chống nhập quá mức `BR25` (`UC05-01`), khóa `yeu_cau_cap_phat` và `phieu_xuat_kho` bằng `FOR UPDATE` chống tạo trùng `PXK` hoặc đua tranh bàn giao/hủy (`CONC-02`), kiểm tra khóa kiểm kê kho đích & tách bạch lý do xuất (`UC06-01`), và sắp xếp khóa theo `maVt`.
- **`pd/kiemkebaocao/KiemKeService.java`** & **`pd/kiemkebaocao/BaoCaoService.java`**: Cưỡng chế kiểm kê mù phía server cho `ROLE_WAREHOUSE_STAFF` (`UC07-01`), chặn trùng/lạ/âm khi nhập số đếm & giải trình (`UC07-02`), chặn null trước khi chốt tồn (`UC07-03`), dùng `XlsxExportHelper.escapeCsvCell` (`XLSX-02`), và lọc XNT theo `tuNgay`/`denNgay` với HTTP `400` khi đầu vào sai (`RPT-01`).

### 3.3. Backend — Tầng `dm` (Truy cập Dữ liệu JDBC thuần)

- **`dm/dam/AbstractDAM.java`**: Bổ sung `translateSqlException` chuyển `SQLState 23*` thành `DataIntegrityViolationException` (`DB-01`).
- **`dm/dam/BaoCaoDAM.java`**: Thêm `findXntByDateRange` tính toán tồn đầu kỳ, nhập/xuất trong khoảng ngày và kết chuyển kỳ không phát sinh (`RPT-01`).
- **`dm/dam/TaiKhoanDAM.java`**, **`NhanVienDAM.java`**, **`KhoDAM.java`**, **`VatTuDAM.java`**: Thêm đếm `ROLE_ADMIN` hoạt động còn lại (`UC01-01`), kiểm tra email không phân biệt hoa/thường (`UC01-02`), kiểm tra tham chiếu `the_kho` (`UC02-04`), và escape ký tự wildcard `LIKE` (`UC02-03`).
- **`dm/dam/TonKhoDAM.java`**, **`YeuCauCapPhatDAM.java`**, **`PhieuNhapKhoDAM.java`**, **`PhieuXuatKhoDAM.java`**: Bổ sung các truy vấn `FOR UPDATE` (`lockVatTuForStockInit`, `findForUpdate`, `lockTransferExportsForUpdate`, `findYeuCauInfoForUpdate`) và `sumRequestedQtyThisMonthByDept`.

### 3.4. Frontend SPA & Hạ tầng

- **`frontend/js/api.js`**, **`app.js`**, **`pages-core.js`**, **`pages-ops.js`**, **`ui.js`**, **`frontend/index.html`**, **`frontend/css/styles.css`**: Khắc phục đồng bộ 9 lỗi UX/nghiệp vụ (`FE-01`..`FE-09`) và bảo mật XSS/CSP (`XSS-01`).
- **`frontend/test-spa.mjs`** *(mới)*: Bộ kiểm thử Node.js `9` subtest xác minh đồng bộ API/DTO Frontend ↔ Backend, XSS, RBAC, BR40, Blind Count và cấu hình hạ tầng.
- **`.gitattributes`** *(mới)*, **`backend/Dockerfile`**, **`infra/docker-compose.yml`**, **`infra/nginx/default.conf`**, **`infra/scripts/backup-db.sh`**, **`infra/scripts/backup-db.ps1`**, **`infra/scripts/gen-self-signed-cert.sh`**: Khắc phục đồng bộ `INFRA-01`..`INFRA-06`.

---

## 4. Bộ Kiểm thử Quy mô lớn & Kết quả Stress Test Đa luồng

### 4.1. Thống kê Bộ Kiểm thử Backend (Maven / JUnit 5 — 11 lớp, 83 tests)

| STT | Lớp kiểm thử (`vn.edu.hust.g8.wms.*`) | Phân loại | Số ca test | Kết quả | Thời gian chạy |
| --- | --- | --- | :---: | :---: | :---: |
| 1 | `AuthAndAdminUc01Test` | Nền tảng (Baseline) | `3` | `PASS` | `1.381 s` |
| 2 | `CatalogAndStockUc02Test` | Nền tảng (Baseline) | `2` | `PASS` | `0.288 s` |
| 3 | `AllocationWorkflowUc03Uc04Test` | Nền tảng (Baseline) | `2` | `PASS` | `1.440 s` |
| 4 | `WarehouseOpsUc05Uc06Test` | Nền tảng (Baseline) | `2` | `PASS` | `0.119 s` |
| 5 | `InventoryAuditAndReportUc07Test` | Nền tảng (Baseline) | `1` | `PASS` | `0.860 s` |
| 6 | `EndToEndLifecycleIntegrationTest` | Nền tảng (Baseline) | `1` | `PASS` | `0.354 s` |
| 7 | `SecurityAndUc01ScaleTest` *(mới)* | Bảo mật, RBAC & UC01 | `13` | `PASS` | `3.742 s` |
| 8 | `CatalogAndUc02ScaleTest` *(mới)* | Danh mục, Kho & UC02 | `12` | `PASS` | `2.350 s` |
| 9 | `AllocationAndOpsScaleTest` *(mới)* | UC03–UC06 & Stock Engine | `20` | `PASS` | `8.620 s` |
| 10 | `ConcurrencyAndStressTest` *(mới)* | Stress Đa luồng | `8` | `PASS` | `1.282 s` |
| 11 | `AuditReportsAndDbIntegrityTest` *(mới)* | UC07, OOXML/CSV, XNT & DB Parity | `19` | `PASS` | `1.641 s` |
| **Tổng** | **11 lớp kiểm thử Backend** | **11 baseline + 72 mới** | **83** | **83/83 PASS** | **26.650 s** *(toàn build)* |

### 4.2. Thống kê Bộ Kiểm thử Frontend & Hạ tầng (`node --test frontend/test-spa.mjs` — 9 subtests)

- **Kiểm tra cú pháp JavaScript (`node --check`)**: `5/5` tệp (`api.js`, `app.js`, `pages-core.js`, `pages-ops.js`, `ui.js`) đạt exit code `0`.
- **Kiểm thử tích hợp tĩnh & đơn vị (`frontend/test-spa.mjs`)**: **`9/9` subtests PASS** (`fail: 0`, `skipped: 0`, `1160.5 ms`):
  1. Cú pháp tất cả module JS sạch lỗi.
  2. Đối khớp toàn bộ endpoint & HTTP method giữa `frontend/js/api.js` và Backend REST Controllers.
  3. Đối khớp trường payload request giữa Frontend và Backend DTOs.
  4. `WmsApi` xử lý token, query params, unwrap `ApiResponse`, callback `401` và `Content-Disposition` (ưu tiên `filename*=`) an toàn.
  5. `WmsUi` thoát chuỗi XSS, xử lý prototype keys an toàn và không sinh inline JS handler.
  6. Toàn bộ HTML & JS không chứa inline event handler (`on*=`) hay `javascript:` URL.
  7. `index.html` có ID duy nhất, thứ tự nạp script hợp lệ; `styles.css` cân bằng ngoặc và có responsive `@media` cho PDA.
  8. Frontend cưỡng chế ma trận điều hướng RBAC, khóa đổi mật khẩu `BR40` và chế độ kiểm kê mù `UC07` cho nhân viên kho.
  9. Cấu hình `infra/docker-compose.yml`, `infra/nginx/default.conf`, `backend/Dockerfile`, `infra/scripts/*` và `.gitattributes` (`*.sh text eol=lf`) khớp yêu cầu triển khai.

### 4.3. Chi tiết Thông số 8 Bài Stress Test Đa luồng (`ConcurrencyAndStressTest`)

Tất cả 8 kịch bản sử dụng `ExecutorService` + `CountDownLatch` đồng bộ xuất phát đồng thời tại một thời điểm trên H2 `MODE=PostgreSQL`:

| Bài test (`ConcurrencyAndStressTest#*`) | Cấu hình luồng & vòng lặp | Bất biến được chứng minh (`INV-05` & `the_kho`) |
| --- | --- | --- |
| `idGenerator_concurrentStressUniquenessDayRolloverAndDbHighWaterSync` | `32` luồng × `40` lần = `1.280` mã + kiểm tra sang ngày mới & nhảy high-water DB `5000` | `1.280/1.280` mã duy nhất theo định dạng `PNK-20990115-\d{3,}`, sang ngày mới reset `-001`, DB jump `5000 -> 5001`. |
| `concurrentFirstTimeImports_sameNewItem_zeroPkCollisionsAndExactBalance` | `16` luồng × `5` đơn vị nhập lần đầu cho vật tư mới chưa có dòng `ton_kho` | `0` lỗi trùng PK; `so_luong_thuc_te == SUM(the_kho) == 80`. |
| `concurrentExports_competingForLimitedStock_zeroOversellAndExactLedger` | `20` luồng × `3` đơn vị cạnh tranh tồn `25` (`CHUYEN_KHO_DI`) | Chính xác `8` thành công (`24` xuất), `12` bị chặn `InsufficientStockException`; tồn cuối `== SUM(the_kho) == 1`. |
| `concurrentApprovals_competingForLimitedStock_zeroOverReservation` | `12` yêu cầu × `2` đơn vị cạnh tranh tồn `15` | Chính xác `7` duyệt (`14` giữ chỗ), `5` bị chặn `InsufficientStockException`; `ton_kha_dung == 1`. |
| `concurrentDoubleApprovalOnSameRequest_onlyOneWinsZeroDoubleReservation` | `10` luồng duyệt đồng thời cùng `1` yêu cầu `5` đơn vị | Chính xác `1` thắng, `9` bị từ chối `BusinessException`; `so_luong_da_giu_cho == 5`, `lich_su_phe_duyet == 1`. |
| `concurrentHandoverAndCancelRace_exactlyOneWinsNoDoubleDeduction` | Phần A: `10` luồng đua `confirmHandover`; Phần B: `5` vòng đua `1 confirmHandover` vs `1 cancelExport` trên cùng `PXK` | Phần A: `1` thắng, `9` `ConflictException`. Phần B: mỗi vòng đúng `1` thắng / `1` `ConflictException`, `0` trừ đúp, `so_luong_da_giu_cho == 0`. |
| `concurrentTwoWayTransferImports_enforcesBr25ZeroOverReceipt` | `10` luồng × `3` đơn vị nhập `CHUYEN_KHO_DEN` đối chiếu với `10` đơn vị đã xuất `CHUYEN_KHO_DI` | Chính xác `3` thành công (`9 <= 10`), `7` bị từ chối theo `BR25`; `ton_kha_dung` kho đích `== 9`. |
| `concurrentMixedImportsAndExports_finalStockMatchesTheKhoLedgerSum` | `16` luồng (`8` luồng nhập × `3` vòng × `4` đv + `8` luồng xuất × `3` vòng × `3` đv) trên tồn ban đầu `50` | `0` ngoại lệ bất thường; `finalStock >= 0`, `INV-05` (`finalStock - reserved >= 0`) và `finalStock == SUM(the_kho)`. |

### 4.4. Lệnh tái lập toàn bộ kiểm thử

```powershell
# 1. Bộ kiểm thử Backend Maven (83 tests / 11 lớp, chạy offline với .m2 cục bộ)
mvn -B -o -f backend/pom.xml "-Dmaven.repo.local=.m2" test

# 2. Bộ kiểm thử Frontend SPA & Infra (9 subtests)
node --test frontend/test-spa.mjs

# 3. Kiểm tra cú pháp 5 tệp JavaScript (Windows PowerShell)
Get-ChildItem frontend/js/*.js | ForEach-Object { node --check $_.FullName }
```

---

## 5. Bài học Kinh nghiệm & Quy tắc Phòng ngừa Tái phát (Post-Sprint Reflection)

1. **Không tin cậy Claim tĩnh trong JWT cho RBAC & Trạng thái Tài khoản (`SEC-02`, `UC01-01`)**: Quyền và vai trò trong JWT chỉ là ảnh chụp tại thời điểm đăng nhập. Mọi request vào hệ thống nghiệp vụ phải nạp lại `roles` / `permissions` và `trang_thai` sống từ CSDL để việc thu hồi quyền hoặc khóa tài khoản có hiệu lực tức thời, đồng thời luôn chặn xóa/khóa `ROLE_ADMIN` cuối cùng ở tầng dịch vụ.
2. **Khóa mức dòng (`FOR UPDATE`) và Thứ tự Khóa Tất định Chống Race Condition & Deadlock (`CONC-01`..`CONC-03`, `UC05-01`)**: Mọi thao tác đọc-rồi-ghi trên cùng thực thể (`yeu_cau_cap_phat`, `phieu_xuat_kho`, `phieu_nhap_kho` điều chuyển, `vat_tu` khi khởi tạo `ton_kho`) bắt buộc phải dùng `SELECT ... FOR UPDATE`. Khi cập nhật nhiều mặt hàng trong một giao dịch, luôn sắp xếp danh sách theo `maVt` tăng dần trước khi khóa `ton_kho` để triệt tiêu nguy cơ deadlock vòng.
3. **Cưỡng chế Kiểm kê Mù (`Blind Count`) & Quy tắc Bảo vệ Tồn kho Phía Máy chủ (`UC07-01`, `FE-01`)**: Mọi ràng buộc che giấu dữ liệu nhạy cảm (`soLuongSoSach`, `chenhLech`) hoặc kiểm tra điều kiện tiên quyết (`BR05`, `BR09`, `BR35`, `BR36`) không bao giờ được chỉ đặt ở Frontend hoặc dựa vào query param từ client (`?blind=false`). Server phải suy diễn vai trò trực tiếp từ `SecurityContext` và tự động cưỡng chế.
4. **An toàn Xuất Dữ liệu OOXML `.xlsx` & CSV (`XLSX-01`, `XLSX-02`)**: Tạo XML thủ công phải chủ động lọc bỏ ký tự điều khiển XML 1.0 bất hợp lệ (`\u0000`–`\u001F` ngoài `\t\n\r`), loại bỏ giá trị số `NaN`/`Infinity`, và mọi tế bào xuất CSV dạng chuỗi đều phải đi qua hàm chuẩn hóa dùng chung `XlsxExportHelper.escapeCsvCell` nhằm trung hòa CSV Formula Injection (`=`, `+`, `-`, `@`, `\t`, `\r`).
5. **Tương thích Đa nền tảng cho Script Hạ tầng (`INFRA-01`, `INFRA-04`, `INFRA-06`)**: Không mặc định `bash` tồn tại trong image Alpine (`postgres:16-alpine` chỉ có BusyBox `/bin/sh`), không pipe dữ liệu nhị phân `pg_dump -Fc` qua text pipeline trên PowerShell 5.1, và luôn khai báo `*.sh text eol=lf` trong `.gitattributes` để ngăn Git trên Windows tự chuyển shell script thành `CRLF`.
