# 21 - Hợp đồng Thông điệp, Đặc tả Phương thức, Bất biến OCL & Chất lượng Thiết kế

> **Học phần**: IT3120 - Phân tích và Thiết kế Hệ thống Thông tin — Đại học Bách Khoa Hà Nội (HUST)  
> **Cơ sở lý thuyết**: `20222-Ch05-ThietKeLop.pdf` (Slides 19–73), `thoa-thuan-thong-diep.odt`, `dac-ta-phuong-thuc.odt`  
> **Đồng bộ kiến trúc 5 Tầng**: Phù hợp 100% với **kiến trúc 5 tầng (`HCI` – `PD` – `DM` – `PA` – `Foundation`)** trong [10-package-diagram.md](./10-package-diagram.md), `design-class-diagram.puml`, `real-sequence-diagrams.puml`, `sequence-diagrams.puml`, `20-real-use-cases.md` và CSDL **23 bảng 3NF + 02 SQL Views + 10 Indexes** `warehouse_db` *(trên các Sơ đồ Tuần tự, các lifeline hiển thị 4 tầng thực thi runtime xuyên suốt 5 tầng gói này)*.

---

## Phần 1 — 14 Hợp đồng Thông điệp (Message Contracts — `HD-01` .. `HD-14`)

Tuân thủ biểu mẫu chuẩn **`thoa-thuan-thong-diep.odt`** (Slide 23 `20222-Ch05-ThietKeLop.pdf`), mỗi Ca sử dụng cốt lõi (`UC01`–`UC07`) được đặc tả **02 hợp đồng thông điệp** ở mức Service công khai.

### UC01 — Quản trị Người dùng & Phân quyền RBAC *(Vũ Hòa Bình — TV1)*

#### Hợp đồng `HD-01`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `taoTaiKhoanVaNhanVien` | **Tên lớp**: `AuthServiceImpl` \| **Mã số**: `HD-01` |
| **Mã khách** | `AuthController` (`POST /api/v1/admin/users-rbac`) |
| **Ca sử dụng liên quan** | `UC01: Quản trị Người dùng & Phân quyền RBAC` |
| **Mô tả các trách nhiệm** | Khởi tạo hồ sơ `NhanVien`, cấp phát tài khoản `TaiKhoan` băm BCrypt, gán tập vai trò RBAC (`tai_khoan_vai_tro`), ghi nhật ký kiểm toán và gửi email thông báo tài khoản mới. |
| **Các tham số nhận được** | `dto: TaoTaiKhoanDTO` *(gồm `maNV`, `hoTen`, `cccd`, `email`, `dienThoai`, `chucVu`, `maPhongBan`, `tenDangNhap`, `dsMaVaiTro`)* |
| **Kiểu dữ liệu trả về** | `TaiKhoanDTO` |
| **Tiền điều kiện** | - Người gọi có vai trò `ROLE_ADMIN`.<br>- `dto.tenDangNhap`, `dto.email`, `dto.cccd` chưa tồn tại trong CSDL (`BR39`).<br>- `dto.maPhongBan` tồn tại và đang `HOAT_DONG`; `dto.dsMaVaiTro` không rỗng (`BR02`). |
| **Hậu điều kiện** | - Lưu bản ghi mới vào `nhan_vien`, `tai_khoan` (`mat_khau_hash` dạng BCrypt `BR01`, `trang_thai = 'CHO_KICH_HOAT'` `BR40`), và `tai_khoan_vai_tro`.<br>- Ghi bản ghi Audit Log hành động `CREATE_ACCOUNT_RBAC` vào `nhat_ky_kiem_toan` (`BR08`).<br>- Gửi email thông báo qua `EmailService`. |

#### Hợp đồng `HD-02`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `capNhatPhanQuyenRBAC` | **Tên lớp**: `AuthServiceImpl` \| **Mã số**: `HD-02` |
| **Mã khách** | `AuthController` (`PUT /api/v1/admin/users/{tenDangNhap}/roles`) |
| **Ca sử dụng liên quan** | `UC01: Quản trị Người dùng & Phân quyền RBAC` |
| **Mô tả các trách nhiệm** | Cập nhật tập vai trò RBAC cho tài khoản hiện có theo nguyên tắc đặc quyền tối thiểu (`BR02`) và lưu vết thay đổi quyền hạn. |
| **Các tham số nhận được** | `tenDangNhap: String`, `dsMaVaiTro: List<String>` |
| **Kiểu dữ liệu trả về** | `Boolean` |
| **Tiền điều kiện** | - Người gọi có vai trò `ROLE_ADMIN`.<br>- `tenDangNhap` tồn tại trong `tai_khoan`; mọi mã trong `dsMaVaiTro` tồn tại trong `vai_tro` và danh sách không rỗng.<br>- Không tự tước quyền `ROLE_ADMIN` của chính tài khoản quản trị duy nhất đang thao tác. |
| **Hậu điều kiện** | - Bảng `tai_khoan_vai_tro` của `tenDangNhap` khớp chính xác với `dsMaVaiTro`.<br>- Bảng `nhat_ky_kiem_toan` ghi nhận chi tiết vai trò cũ $\rightarrow$ vai trò mới (`BR08`).<br>- Trả về `true`. |

---

### UC02 — Quản lý Danh mục & Hồ sơ Vật tư, Thiết bị *(Nguyễn Trung Ngân — TV4)*

#### Hợp đồng `HD-03`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `luuDanhMucVatTu` | **Tên lớp**: `VatTuServiceImpl` \| **Mã số**: `HD-03` |
| **Mã khách** | `VatTuController` (`PUT /api/v1/catalog/categories/{maDM}`) |
| **Ca sử dụng liên quan** | `UC02: Quản lý Danh mục & Hồ sơ Vật tư, Thiết bị` |
| **Mô tả các trách nhiệm** | Thêm mới hoặc cập nhật nút trên cây danh mục phân cấp `danh_muc`, kiểm tra chống lặp vòng vô hạn (`BR11`) và kiểm tra trùng tên cùng cấp (`BR10`). |
| **Các tham số nhận được** | `dto: DanhMucDTO` *(gồm `maDanhMuc`, `tenDanhMuc`, `maDanhMucCha`, `moTa`)* |
| **Kiểu dữ liệu trả về** | `DanhMucDTO` |
| **Tiền điều kiện** | - Người gọi có quyền `CATALOG_MANAGE` (`ROLE_WAREHOUSE_MGR`).<br>- Nếu `dto.maDanhMucCha != null` thì `maDanhMucCha` phải tồn tại trong `danh_muc` và không tạo chu trình với `dto.maDanhMuc` (`BR11`).<br>- `dto.tenDanhMuc` không trùng với danh mục anh em cùng `maDanhMucCha` (`BR10`). |
| **Hậu điều kiện** | - Lưu hoặc cập nhật bản ghi trong bảng `danh_muc`.<br>- Cấu trúc cây danh mục bảo toàn tính phi chu trình (DAG / Tree).<br>- Trả về `DanhMucDTO` đã lưu. |

#### Hợp đồng `HD-04`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `taoHoacCapNhatVatTu` | **Tên lớp**: `VatTuServiceImpl` \| **Mã số**: `HD-04` |
| **Mã khách** | `VatTuController` (`POST /api/v1/catalog/items`) |
| **Ca sử dụng liên quan** | `UC02: Quản lý Danh mục & Hồ sơ Vật tư, Thiết bị` |
| **Mô tả các trách nhiệm** | Khai báo mới hoặc cập nhật thông số kỹ thuật, ĐVT, danh mục cho thực thể `VatTu` (bảng `vat_tu`) và cấu hình ngưỡng tồn an toàn (`nguongToiThieu`/`nguongToiDa` trên `ton_kho`). |
| **Các tham số nhận được** | `dto: VatTuRequestDTO` *(gồm `maVT`, `tenVT`, `donViTinh`, `quyCach`, `nguongTonKho`, `maDanhMuc`, `trangThai`, `isNew`)* |
| **Kiểu dữ liệu trả về** | `VatTuResponseDTO` |
| **Tiền điều kiện** | - Người gọi có quyền `ITEM_MANAGE`.<br>- Nếu thêm mới: `dto.maVT` chưa tồn tại (`BR04`); nếu cập nhật: không thay đổi `maVT` (`BR07`).<br>- `dto.nguongTonKho >= 0` (`BR06`) và `dto.maDanhMuc` là danh mục hợp lệ (`BR05`). |
| **Hậu điều kiện** | - Bản ghi trong `vat_tu` (và định mức trong `ton_kho` nếu khởi tạo) được lưu/cập nhật đúng thông số.<br>- Ghi nhận vào `nhat_ky_kiem_toan` (`BR08`).<br>- Trả về `VatTuResponseDTO`. |

---

### UC03 — Lập & Theo dõi Yêu cầu Cấp phát Vật tư *(Lý Công Hiếu — TV2)*

#### Hợp đồng `HD-05`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `lapYeuCauCapPhat` | **Tên lớp**: `YeuCauCapPhatServiceImpl` \| **Mã số**: `HD-05` |
| **Mã khách** | `YeuCauCapPhatController` (`POST /api/v1/allocations/requests`) |
| **Ca sử dụng liên quan** | `UC03: Lập & Theo dõi Yêu cầu Cấp phát Vật tư` |
| **Mô tả các trách nhiệm** | Sinh mã phiếu `YC-YYYYMMDD-XXX`, kiểm tra định mức sử dụng kỳ của phòng ban (`BR35`), lưu phiếu yêu cầu cùng danh sách `ChiTietYeuCau` ở trạng thái `CHO_DUYET` và thông báo tới Quản lý kho. |
| **Các tham số nhận được** | `dto: YeuCauRequestDTO` *(gồm `maPhongBan`, `maNVYeuCau`, `mucDichSuDung`, `ngayCanNhan`, `dsChiTiet`)* |
| **Kiểu dữ liệu trả về** | `YeuCauResponseDTO` |
| **Tiền điều kiện** | - Người gọi có quyền `REQUEST_CREATE` và trực thuộc `dto.maPhongBan`.<br>- `dto.mucDichSuDung` khác rỗng (`BR33`), `dto.ngayCanNhan >= CURRENT_DATE` (`BR36`).<br>- `dto.dsChiTiet` có $\ge 1$ dòng, mỗi dòng có `soLuongYeuCau > 0` (`BR34`) và `VatTu` đang `DANG_SU_DUNG`. |
| **Hậu điều kiện** | - Tạo mới `yeu_cau_cap_phat` (`trang_thai = 'CHO_DUYET'`) và các dòng `chi_tiet_yeu_cau` (`so_luong_duyet = 0`).<br>- Gắn cờ cảnh báo `vuotDinhMuc` nếu vượt `phong_ban.han_muc_ky` *(hạn mức cấp phát nội bộ tính theo **đơn vị quy chuẩn định mức kỳ**, không phải giá mua bán thương mại — `BR35`)*.<br>- Gửi email thông báo cho Quản lý kho. |

#### Hợp đồng `HD-06`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `huyYeuCauCapPhat` | **Tên lớp**: `YeuCauCapPhatServiceImpl` \| **Mã số**: `HD-06` |
| **Mã khách** | `YeuCauCapPhatController` (`DELETE /api/v1/allocations/requests/{maYC}`) |
| **Ca sử dụng liên quan** | `UC03: Lập & Theo dõi Yêu cầu Cấp phát Vật tư` |
| **Mô tả các trách nhiệm** | Cho phép cán bộ phòng ban đã lập phiếu hủy phiếu yêu cầu khi phiếu chưa được Quản lý kho thẩm định phê duyệt. |
| **Các tham số nhận được** | `maYeuCau: String`, `maNVThucHien: String` |
| **Kiểu dữ liệu trả về** | `Boolean` |
| **Tiền điều kiện** | - `maYeuCau` tồn tại trong `yeu_cau_cap_phat` với `trang_thai = 'CHO_DUYET'`.<br>- `maNVThucHien` là người lập phiếu hoặc thuộc cùng `ma_phong_ban` có quyền `REQUEST_CREATE`. |
| **Hậu điều kiện** | - Cập nhật `yeu_cau_cap_phat.trang_thai = 'DA_HUY'`.<br>- Không ảnh hưởng tới `ton_kho.so_luong_da_giu_cho` (vì phiếu chưa duyệt).<br>- Ghi Audit Log và trả về `true`. |

---

### UC04 — Thẩm định & Phê duyệt Yêu cầu Cấp phát *(Phạm Duy Hiếu — TV3)*

#### Hợp đồng `HD-07`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `pheDuyetYeuCau` | **Tên lớp**: `YeuCauCapPhatServiceImpl` \| **Mã số**: `HD-07` |
| **Mã khách** | `YeuCauCapPhatController` (`PUT /api/v1/allocations/requests/{maYC}/decision`) |
| **Ca sử dụng liên quan** | `UC04: Thẩm định & Phê duyệt Yêu cầu Cấp phát` |
| **Mô tả các trách nhiệm** | Thẩm định đối soát tồn kho khả dụng, giữ chỗ tồn kho (`so_luong_da_giu_cho`) tại kho xuất cho từng mặt hàng được duyệt (toàn phần hoặc một phần), chuyển phiếu sang `DA_DUYET` và gửi email thông báo. |
| **Các tham số nhận được** | `maYeuCau: String`, `duyetDTO: PheDuyetDTO` *(gồm `maNVDuyet`, `maKhoXuat`, `dsMucDuyet[{maVT, soLuongDuyet}]`, `ghiChu`)* |
| **Kiểu dữ liệu trả về** | `Boolean` |
| **Tiền điều kiện** | - Người gọi có quyền `REQUEST_APPROVE`.<br>- Phiếu `maYeuCau` đang ở trạng thái `CHO_DUYET`.<br>- Với mọi mục: `0 <= soLuongDuyet <= chiTiet.soLuongYeuCau` (`BR38`), tổng số duyệt $> 0$, kho không khóa kiểm kê (`BR23`) và tồn khả dụng `>= soLuongDuyet` (`BR21`). |
| **Hậu điều kiện** | - Cập nhật `chi_tiet_yeu_cau.so_luong_duyet`, `yeu_cau_cap_phat.trang_thai = 'DA_DUYET'`, `ma_nv_duyet`, `ngay_duyet`.<br>- Tăng `ton_kho.so_luong_da_giu_cho += soLuongDuyet` trong Transaction ACID.<br>- Ghi Audit Log và gửi email thông báo tới Phòng ban. |

#### Hợp đồng `HD-08`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `tuChoiYeuCau` | **Tên lớp**: `YeuCauCapPhatServiceImpl` \| **Mã số**: `HD-08` |
| **Mã khách** | `YeuCauCapPhatController` (`PUT /api/v1/allocations/requests/{maYC}/decision`) |
| **Ca sử dụng liên quan** | `UC04: Thẩm định & Phê duyệt Yêu cầu Cấp phát` |
| **Mô tả các trách nhiệm** | Từ chối phiếu yêu cầu cấp phát kèm lý do bắt buộc (`BR37`), chuyển trạng thái sang `TU_CHOI` và gửi email phản hồi cho phòng ban. |
| **Các tham số nhận được** | `maYeuCau: String`, `maNVDuyet: String`, `lyDo: String` |
| **Kiểu dữ liệu trả về** | `Boolean` |
| **Tiền điều kiện** | - Người gọi có quyền `REQUEST_APPROVE`.<br>- Phiếu `maYeuCau` đang ở trạng thái `CHO_DUYET`.<br>- `lyDo` không được null hoặc chuỗi trắng (`BR37`). |
| **Hậu điều kiện** | - `yeu_cau_cap_phat` cập nhật `trang_thai = 'TU_CHOI'`, `ly_do_tu_choi = lyDo`, `ma_nv_duyet`, `ngay_duyet`.<br>- Không phát sinh giữ chỗ tồn kho; gửi email kèm lý do từ chối và trả về `true`. |

---

### UC05 — Quản lý Nhập kho & Điều chuyển Vật tư *(Hoàng Trọng Đức Anh — TV5)*

#### Hợp đồng `HD-09`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `taoPhieuNhapKho` | **Tên lớp**: `NhapKhoServiceImpl` \| **Mã số**: `HD-09` |
| **Mã khách** | `NhapKhoController` (`POST /api/v1/warehouse/imports`) |
| **Ca sử dụng liên quan** | `UC05: Quản lý Nhập kho & Điều chuyển Vật tư` |
| **Mô tả các trách nhiệm** | Tạo chứng từ `PhieuNhapKho` qua `PhieuKhoFactory`, ghi nhận chi tiết vị trí kệ (`MucNhap`), cộng tồn kho nguyên tử (`BR18`) và ghi bút toán tăng vào sổ cái `TheKho`. |
| **Các tham số nhận được** | `dto: PhieuNhapRequestDTO` *(gồm `maKho`, `maKhoNguon`, `maNVNhap`, `lyDoNhap`, `maPhongBanGiao`, `dsMucHang[{maVT, soLuong, maViTri}]`, `ghiChu`)* |
| **Kiểu dữ liệu trả về** | `PhieuNhapResponseDTO` |
| **Tiền điều kiện** | - Thủ kho có quyền `STOCK_IN`.<br>- `dto.maKho` và mọi `maVT` tồn tại (`BR16`: `DANG_SU_DUNG`), mỗi dòng `soLuong > 0` (`BR15`).<br>- Nếu `CHUYEN_KHO_DEN`: `maKhoNguon != null` và khớp chứng từ xuất kho nguồn (`BR25`); kho nhận không bị khóa kiểm kê (`BR27`). |
| **Hậu điều kiện** | - Lưu `phieu_nhap_kho` (`DA_XAC_NHAN` — `BR17`) và `muc_nhap_kho`.<br>- Tăng `ton_kho.so_luong_thuc_te` tương ứng cho từng mặt hàng.<br>- Ghi bút toán `NHAP_KHO` bất biến vào `the_kho` và trả về `PhieuNhapResponseDTO`. |

#### Hợp đồng `HD-10`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `congTonKho` | **Tên lớp**: `TonKhoServiceImpl` \| **Mã số**: `HD-10` |
| **Mã khách** | `NhapKhoServiceImpl`, `KiemKeServiceImpl` |
| **Ca sử dụng liên quan** | `UC05: Quản lý Nhập kho & Điều chuyển Vật tư`, `UC07: Kiểm kê Kho hàng` |
| **Mô tả các trách nhiệm** | Thực hiện cộng tăng số lượng tồn vật lý trong giao dịch ACID (sử dụng khóa dòng `FOR UPDATE`), đảm bảo không vi phạm khóa kiểm kê và phát sự kiện tới `TonKhoObserver`. |
| **Các tham số nhận được** | `maKho: String`, `maVT: String`, `soLuong: Integer` |
| **Kiểu dữ liệu trả về** | `Boolean` |
| **Tiền điều kiện** | - `maKho`, `maVT` tồn tại trong CSDL; `soLuong > 0`.<br>- Nếu không phải thao tác cân đối nội tại của `KiemKeServiceImpl`, bản ghi `ton_kho` không được ở trạng thái `dang_khoa_kiem_ke = TRUE` (`BR27`). |
| **Hậu điều kiện** | - `ton_kho.so_luong_thuc_te = ton_kho.so_luong_thuc_te + soLuong` (hoặc tạo mới nếu chưa có dòng `(maKho, maVT)`).<br>- Kích hoạt `AuditLogObserver`; trả về `true`. |

---

### UC06 — Quản lý Xuất kho & Bàn giao Cấp phát *(Đỗ Duy Đức — TV6)*

#### Hợp đồng `HD-11`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `taoPhieuXuatKho` | **Tên lớp**: `XuatKhoServiceImpl` \| **Mã số**: `HD-11` |
| **Mã khách** | `XuatKhoController` (`POST /api/v1/warehouse/exports`) |
| **Ca sử dụng liên quan** | `UC06: Quản lý Xuất kho & Bàn giao Cấp phát` |
| **Mô tả các trách nhiệm** | Lập phiếu xuất kho (`PhieuXuatKho`) và biên bản bàn giao (`BienBanBanGiao`), trừ tồn kho nguyên tử (`BR24`), ghi sổ `TheKho`, hoàn tất `YeuCauCapPhat` và kích hoạt cảnh báo tồn thấp nếu chạm ngưỡng. |
| **Các tham số nhận được** | `dto: PhieuXuatRequestDTO` *(gồm `maKho`, `maNVXuat`, `maYeuCau`, `maPhongBanNhan`, `maKhoNhan`, `lyDoXuat`, `maNVNhan`, `dsMucHang[{maVT, slYeuCau, slThucXuat}]`)* |
| **Kiểu dữ liệu trả về** | `PhieuXuatResponseDTO` |
| **Tiền điều kiện** | - Thủ kho có quyền `STOCK_OUT`.<br>- Nếu `lyDoXuat = CAP_PHAT_PHONG_BAN`: `dto.maYeuCau` bắt buộc ở trạng thái `DA_DUYET` (`BR22`) và `slThucXuat <= soLuongDuyet` (`BR38`).<br>- Kho không khóa kiểm kê (`BR23`) và tồn kho đủ cho tất cả các dòng (`BR21`). |
| **Hậu điều kiện** | - Lưu `phieu_xuat_kho` (`DA_XAC_NHAN`, gộp `ma_bbbg`, `thoi_gian_ky_nhan`, `xac_nhan_hai_ben = TRUE`), `muc_xuat_kho`.<br>- Giảm `ton_kho.so_luong_thuc_te` và giải phóng `so_luong_da_giu_cho`; ghi `the_kho` (`XUAT_KHO`).<br>- Cập nhật `yeu_cau_cap_phat.trang_thai = 'HOAN_THANH'` (nếu cấp phát). |

#### Hợp đồng `HD-12`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `truTonKho` | **Tên lớp**: `TonKhoServiceImpl` \| **Mã số**: `HD-12` |
| **Mã khách** | `XuatKhoServiceImpl`, `KiemKeServiceImpl` |
| **Ca sử dụng liên quan** | `UC06: Quản lý Xuất kho & Bàn giao Cấp phát`, `UC07: Kiểm kê Kho hàng` |
| **Mô tả các trách nhiệm** | Thực hiện trừ tồn kho vật lý chống xuất âm (`BR21`), kiểm tra khóa kiểm kê (`BR23`), và gọi `notifyObservers(...)` để `LowStockAlertObserver` phát cảnh báo nếu `soLuongMoi <= nguongTonKho`. |
| **Các tham số nhận được** | `maKho: String`, `maVT: String`, `soLuong: Integer` |
| **Kiểu dữ liệu trả về** | `Boolean` |
| **Tiền điều kiện** | - `soLuong > 0`.<br>- Dòng `ton_kho(maKho, maVT)` tồn tại, có `so_luong_thuc_te >= soLuong` (`BR21`) và không bị khóa kiểm kê ngoài ngữ cảnh duyệt kiểm kê (`BR23`). |
| **Hậu điều kiện** | - `ton_kho.so_luong_thuc_te = ton_kho.so_luong_thuc_te - soLuong` (`>= 0`).<br>- Nếu `ton_kho.so_luong_thuc_te <= ton_kho.nguong_toi_thieu` (`BR06`, đồng bộ View `v_canh_bao_ton_kho`): kích hoạt `LowStockAlertObserver` gửi email cảnh báo đỏ cho Quản lý kho. |

---

### UC07 — Kiểm kê Kho hàng & Báo cáo Thống kê *(Hồ Hà An Nam — TV7)*

#### Hợp đồng `HD-13`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `khoiTaoPhienKiemKe` | **Tên lớp**: `KiemKeServiceImpl` \| **Mã số**: `HD-13` |
| **Mã khách** | `KiemKeController` (`POST /api/v1/inventory/audits`) |
| **Ca sử dụng liên quan** | `UC07: Kiểm kê Kho hàng & Báo cáo Thống kê` |
| **Mô tả các trách nhiệm** | Khởi tạo phiên kiểm kê mới (`PKK-YYYYMMDD-XXX`), chụp ảnh chốt số dư sổ sách (`so_luong_so_sach`) cho phạm vi kho kiểm kê và bật khóa giao dịch xuất/nhập (`dang_khoa_kiem_ke = TRUE`). |
| **Các tham số nhận được** | `dto: KiemKeRequestDTO` *(gồm `maKho`, `maNVKiemKe`, `phamVi`, `dsMaVTPhamVi`, `ghiChu`)* |
| **Kiểu dữ liệu trả về** | `PhienKiemKeDTO` |
| **Tiền điều kiện** | - Người gọi có quyền `STOCK_AUDIT`.<br>- Tại thời điểm khởi tạo, kho `dto.maKho` chưa có phiên kiểm kê nào ở trạng thái `DANG_KIEM_DEM` hoặc `CHO_GIAI_TRINH` (`BR26`). |
| **Hậu điều kiện** | - Tạo `phien_kiem_ke` (`DANG_KIEM_DEM`) và các dòng `muc_kiem_ke` chốt `so_luong_so_sach = ton_kho.so_luong_thuc_te`.<br>- Cập nhật `ton_kho.dang_khoa_kiem_ke = TRUE` trên phạm vi kiểm kê (`BR27`).<br>- Trả về `PhienKiemKeDTO` kèm bảng kiểm đếm (Count Sheet). |

#### Hợp đồng `HD-14`
| Trường Hợp đồng | Nội dung |
|:--|:--|
| **Tên phương thức**: `pheDuyetVaCanBangKho` | **Tên lớp**: `KiemKeServiceImpl` \| **Mã số**: `HD-14` |
| **Mã khách** | `KiemKeController` (`PUT /api/v1/inventory/audits/{maPhien}/approve`) |
| **Ca sử dụng liên quan** | `UC07: Kiểm kê Kho hàng & Báo cáo Thống kê` |
| **Mô tả các trách nhiệm** | Xác thực giải trình sai lệch (`BR28`), tự động sinh phiếu nhập cân đối (`chenhLech > 0`) hoặc phiếu xuất cân đối (`chenhLech < 0`) theo `BR29`, cập nhật `ton_kho`, ghi `the_kho` và mở khóa kho. |
| **Các tham số nhận được** | `maPhien: String`, `dsGiaiTrinh: List<MucKiemKeDTO>`, `maNVDuyet: String` |
| **Kiểu dữ liệu trả về** | `BaoCaoChenhLechDTO` |
| **Tiền điều kiện** | - Người gọi có quyền `STOCK_AUDIT` (`ROLE_WAREHOUSE_MGR`).<br>- `maPhien` tồn tại và chưa ở trạng thái `DA_PHE_DUYET` / `DA_HUY`.<br>- Mọi mục có `chenhLech != 0` đều có `lyDoChenhLech` khác rỗng (`BR28`). |
| **Hậu điều kiện** | - Sinh tự động `phieu_nhap_kho` / `phieu_xuat_kho` (`CAN_DOI_KIEM_KE`) và ghi `the_kho` (`DIEU_CHINH_KIEM_KE`).<br>- Cập nhật `ton_kho.so_luong_thuc_te = so_luong_thuc_te` và đặt lại `dang_khoa_kiem_ke = FALSE`.<br>- Đóng phiên (`DA_PHE_DUYET`) và trả về `BaoCaoChenhLechDTO`. |

---

## Phần 2 — 07 Đặc tả Phương thức Lõi (Method Specifications — `M-01` .. `M-07`)

Tuân thủ đầy đủ biểu mẫu **`dac-ta-phuong-thuc.odt`** / **Slide 25 (`20222-Ch05-ThietKeLop.pdf`)** cho 07 phương thức trọng tâm của 07 thành viên.

### Đặc tả `M-01`: `AuthServiceImpl.taoTaiKhoanVaNhanVien` *(UC01 — Vũ Hòa Bình)*

| Trường Đặc tả (Slide 25) | Nội dung Chi tiết |
|:--|:--|
| **Tên phương thức**: `taoTaiKhoanVaNhanVien` | **Tên lớp**: `AuthServiceImpl` \| **ID**: `M-01` |
| **Mã thỏa thuận**: `HD-01` | **Lập trình viên**: **Vũ Hòa Bình (TV1)** \| **Thời hạn**: Tuần 10 |
| **Ngôn ngữ lập trình** | `[ ] Visual Basic   [ ] Smalltalk   [ ] C++   [x] Java (Java 17 / Spring Boot 3)` |
| **Kích hoạt / Sự kiện** | Admin nhấn nút **"Lưu Nhân viên & Cấp quyền"** trên `UserRBACView` gửi `POST /api/v1/admin/users-rbac`. |

| Các tham số nhận được: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `dto: TaoTaiKhoanDTO` | Payload chứa hồ sơ `NhanVien`, `tenDangNhap`, `dsMaVaiTro` |

| Thông điệp đã gửi & tham số (`TênLớp.TênPhươngThức`) | Kiểu dữ liệu của tham số | Ghi chú |
|:--|:--|:--|
| `AuthDAM.existsByEmailOrCCCD(email, cccd)` | `(String, String)` | Kiểm tra trùng Email/CCCD theo `BR39` |
| `PasswordEncoder.encode(rawPassword)` | `(CharSequence)` | Băm BCrypt 1 chiều theo `BR01` |
| `AuthDAM.saveNhanVienAndTaiKhoan(nv, tk, dsVaiTro)` | `(NhanVien, TaiKhoan, List<String>)` | Lưu ACID vào 3 bảng `nhan_vien`, `tai_khoan`, `tai_khoan_vai_tro` |
| `AuthDAM.saveAuditLog(log)` | `(NhatKyKiemToan)` | Ghi vết phân quyền theo `BR08` |
| `EmailService.guiThongBao(to, subject, body)` | `(String, String, String)` | Gửi thông tin kích hoạt tới email nhân viên |

| Tham số trả về: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `TaiKhoanDTO` | Thông tin tài khoản vừa cấp (ẩn `matKhauHash`) |

**Đặc tả giải thuật (`M-01`):**
```java
@Transactional(rollbackFor = Exception.class)
public TaiKhoanDTO taoTaiKhoanVaNhanVien(TaoTaiKhoanDTO dto) {
    // Bước 1: Kiểm tra tính hợp lệ cơ bản & danh sách vai trò (BR02)
    if (dto.getDsMaVaiTro() == null || dto.getDsMaVaiTro().isEmpty()) {
        throw new BusinessRuleException("BR02: Tài khoản phải được gán tối thiểu 1 vai trò RBAC");
    }
    if (authDAM.existsByEmailOrCCCD(dto.getEmail(), dto.getCccd())) {
        throw new DuplicateResourceException("BR39: Email hoặc CCCD đã tồn tại trong hệ thống");
    }
    if (authDAM.existsByTenDangNhap(dto.getTenDangNhap())) {
        throw new DuplicateResourceException("Tên đăng nhập đã được sử dụng");
    }

    // Bước 2: Sinh mật khẩu tạm & băm BCrypt (BR01, BR40)
    String tempPassword = SecurityTokenGenerator.generateRandomPassword(12);
    String matKhauHash = passwordEncoder.encode(tempPassword);

    try {
        // Bước 3: Tạo Entity NhanVien & TaiKhoan
        NhanVien nv = new NhanVien(dto.getMaNV(), dto.getHoTen(), dto.getCccd(),
                dto.getEmail(), dto.getDienThoai(), dto.getChucVu(), dto.getMaPhongBan());
        TaiKhoan tk = new TaiKhoan(dto.getTenDangNhap(), matKhauHash, nv.getMaNV(),
                TrangThaiTaiKhoan.CHO_KICH_HOAT);

        // Bước 4: Lưu CSDL & gán vai trò trong 1 Transaction ACID
        authDAM.saveNhanVienAndTaiKhoan(nv, tk, dto.getDsMaVaiTro());

        // Bước 5: Ghi Nhật ký kiểm toán (BR08)
        NhatKyKiemToan log = NhatKyKiemToan.of(SecurityContextUtil.currentUsername(),
                "CREATE_ACCOUNT_RBAC", "tai_khoan", tk.getTenDangNhap(),
                "Cấp tài khoản cho " + nv.getMaNV() + " với vai trò " + dto.getDsMaVaiTro());
        authDAM.saveAuditLog(log);

        // Bước 6: Gửi email thông báo (lỗi SMTP không làm rollback transaction DB)
        try {
            emailService.guiThongBao(nv.getEmail(), "Cấp tài khoản hệ thống Internal WMS",
                    "Tên đăng nhập: " + tk.getTenDangNhap() + " | Mật khẩu tạm: " + tempPassword);
        } catch (MailException mailEx) {
            asyncMailRetryQueue.enqueue(nv.getEmail(), tk.getTenDangNhap());
        }
        return TaiKhoanDTO.from(tk, nv, dto.getDsMaVaiTro());
    } catch (DataAccessException sqlEx) {
        // Tự động ROLLBACK toàn bộ transaction tại @Transactional
        throw new PersistenceException("Lỗi lưu hồ sơ nhân sự và tài khoản RBAC", sqlEx);
    }
}
```
**Các ghi chú khác**: Không bao giờ trả về `tempPassword` hoặc `matKhauHash` trong REST Response JSON (`TaiKhoanDTO`).

---

### Đặc tả `M-02`: `VatTuServiceImpl.luuDanhMucVatTu` *(UC02 — Nguyễn Trung Ngân)*

| Trường Đặc tả (Slide 25) | Nội dung Chi tiết |
|:--|:--|
| **Tên phương thức**: `luuDanhMucVatTu` | **Tên lớp**: `VatTuServiceImpl` \| **ID**: `M-02` |
| **Mã thỏa thuận**: `HD-03` | **Lập trình viên**: **Nguyễn Trung Ngân (TV4)** \| **Thời hạn**: Tuần 10 |
| **Ngôn ngữ lập trình** | `[ ] Visual Basic   [ ] Smalltalk   [ ] C++   [x] Java (Java 17 / Spring Boot 3)` |
| **Kích hoạt / Sự kiện** | Quản lý kho bấm **"Lưu Nhóm Danh mục"** trên `VatTuCatalogView` gửi `PUT /api/v1/catalog/categories/{maDM}`. |

| Các tham số nhận được: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `dto: DanhMucDTO` | Thông tin danh mục cần tạo/cập nhật (`maDanhMuc`, `tenDanhMuc`, `maDanhMucCha`, `moTa`) |

| Thông điệp đã gửi & tham số (`TênLớp.TênPhươngThức`) | Kiểu dữ liệu của tham số | Ghi chú |
|:--|:--|:--|
| `VatTuDAM.findAllCategories()` | `()` | Tải bản đồ quan hệ cha–con hiện hành của `danh_muc` |
| `VatTuDAM.existsSiblingName(tenDM, maCha, maDM)` | `(String, String, String)` | Kiểm tra `BR10` trùng tên cùng cấp |
| `VatTuDAM.saveCategory(dm)` | `(DanhMuc)` | Thực thi `INSERT ... ON CONFLICT DO UPDATE` |

| Tham số trả về: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `DanhMucDTO` | Nút danh mục sau khi lưu thành công |

**Đặc tả giải thuật (`M-02`):**
```java
@Transactional(rollbackFor = Exception.class)
public DanhMucDTO luuDanhMucVatTu(DanhMucDTO dto) {
    // Bước 1: Kiểm tra tên trùng trong cùng cấp danh mục cha (BR10)
    if (vatTuDAM.existsSiblingName(dto.getTenDanhMuc(), dto.getMaDanhMucCha(), dto.getMaDanhMuc())) {
        throw new BusinessRuleException("BR10: Tên danh mục đã tồn tại trong cùng cấp cha");
    }

    // Bước 2: Phát hiện chu trình cây danh mục theo hướng đi ngược lên tổ tiên (BR11)
    if (dto.getMaDanhMucCha() != null) {
        if (dto.getMaDanhMuc().equals(dto.getMaDanhMucCha())) {
            throw new BusinessRuleException("BR11: Danh mục không thể tự làm cha của chính mình");
        }
        Map<String, String> parentMap = vatTuDAM.findAllCategories().stream()
                .collect(Collectors.toMap(DanhMuc::getMaDanhMuc, DanhMuc::getMaDanhMucCha));
        if (!parentMap.containsKey(dto.getMaDanhMucCha())) {
            throw new ResourceNotFoundException("Danh mục cha không tồn tại: " + dto.getMaDanhMucCha());
        }
        String cursor = dto.getMaDanhMucCha();
        Set<String> visited = new HashSet<>();
        while (cursor != null) {
            if (cursor.equals(dto.getMaDanhMuc()) || !visited.add(cursor)) {
                throw new BusinessRuleException("BR11: Chọn danh mục con làm cha sẽ tạo chu trình vô hạn");
            }
            cursor = parentMap.get(cursor);
        }
    }

    // Bước 3: Lưu nút danh mục vào PostgreSQL
    DanhMuc dm = new DanhMuc(dto.getMaDanhMuc(), dto.getTenDanhMuc(), dto.getMoTa(), dto.getMaDanhMucCha());
    return vatTuDAM.saveCategory(dm);
}
```
**Các ghi chú khác**: Giải thuật kiểm tra tổ tiên chạy trong độ phức tạp $O(h)$ với $h$ là độ sâu cây danh mục, đảm bảo an toàn tuyệt đối khỏi lỗi đệ quy vô hạn khi render cây danh mục.

---

### Đặc tả `M-03`: `YeuCauCapPhatServiceImpl.lapYeuCauCapPhat` *(UC03 — Lý Công Hiếu)*

| Trường Đặc tả (Slide 25) | Nội dung Chi tiết |
|:--|:--|
| **Tên phương thức**: `lapYeuCauCapPhat` | **Tên lớp**: `YeuCauCapPhatServiceImpl` \| **ID**: `M-03` |
| **Mã thỏa thuận**: `HD-05` | **Lập trình viên**: **Lý Công Hiếu (TV2)** \| **Thời hạn**: Tuần 10 |
| **Ngôn ngữ lập trình** | `[ ] Visual Basic   [ ] Smalltalk   [ ] C++   [x] Java (Java 17 / Spring Boot 3)` |
| **Kích hoạt / Sự kiện** | Đại diện phòng ban nhấn **"Gửi Yêu cầu Cấp phát"** trên `YeuCauCapPhatView` gửi `POST /api/v1/allocations/requests`. |

| Các tham số nhận được: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `dto: YeuCauRequestDTO` | Thông tin phiếu đề nghị và danh sách mặt hàng cần cấp phát |

| Thông điệp đã gửi & tham số (`TênLớp.TênPhươngThức`) | Kiểu dữ liệu của tham số | Ghi chú |
|:--|:--|:--|
| `YeuCauCapPhatDAM.checkDepartmentQuota(maPB)` | `(String)` | Truy vấn `phong_ban.han_muc_ky` (đơn vị quy chuẩn định mức kỳ) và tổng lượng đã đề xuất trong kỳ |
| `YeuCauCapPhat.themChiTiet(maVT, soLuongYC)` | `(String, Integer)` | Tạo `ChiTietYeuCau` hợp thành bên trong `YeuCauCapPhat` |
| `YeuCauCapPhatDAM.saveWithDetails(yc)` | `(YeuCauCapPhat)` | Lưu ACID vào `yeu_cau_cap_phat` và `chi_tiet_yeu_cau` |
| `EmailService.guiThongBao(to, subject, body)` | `(String, String, String)` | Thông báo Quản lý kho có yêu cầu chờ duyệt mới |

| Tham số trả về: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `YeuCauResponseDTO` | Mã phiếu `YC-YYYYMMDD-XXX`, trạng thái `CHO_DUYET`, cờ `vuotDinhMuc` |

**Đặc tả giải thuật (`M-03`):**
```java
@Transactional(rollbackFor = Exception.class)
public YeuCauResponseDTO lapYeuCauCapPhat(YeuCauRequestDTO dto) {
    // Bước 1: Kiểm tra quy tắc đầu vào (BR33, BR34, BR36)
    if (dto.getMucDichSuDung() == null || dto.getMucDichSuDung().isBlank()) {
        throw new BusinessRuleException("BR33: Mục đích sử dụng là bắt buộc");
    }
    if (dto.getNgayCanNhan().isBefore(LocalDate.now())) {
        throw new BusinessRuleException("BR36: Ngày cần nhận phải >= ngày hiện tại");
    }
    if (dto.getDsChiTiet() == null || dto.getDsChiTiet().isEmpty()) {
        throw new BusinessRuleException("Phiếu yêu cầu phải chứa ít nhất 1 mặt hàng");
    }

    // Bước 2: Sinh mã tự động YC-YYYYMMDD-XXX (BR32) & khởi tạo Entity Header
    String maYC = yeuCauDAM.generateNextRequestCode(LocalDate.now());
    YeuCauCapPhat yc = new YeuCauCapPhat(maYC, dto.getMaPhongBan(), dto.getMaNVYeuCau(),
            dto.getMucDichSuDung(), TrangThaiYeuCau.CHO_DUYET);

    int tongDeXuat = 0;
    for (ChiTietReqDTO item : dto.getDsChiTiet()) {
        if (item.getSoLuongYeuCau() == null || item.getSoLuongYeuCau() <= 0) {
            throw new BusinessRuleException("BR34: Số lượng yêu cầu phải > 0");
        }
        yc.themChiTiet(item.getMaVT(), item.getSoLuongYeuCau(), item.getGhiChu());
        tongDeXuat += item.getSoLuongYeuCau();
    }

    // Bước 3: Kiểm tra định mức kỳ phòng ban tính theo đơn vị quy chuẩn định mức kỳ (BR35, DI-04) -> gắn cảnh báo nếu vượt
    QuotaStatusDTO quota = yeuCauDAM.checkDepartmentQuota(dto.getMaPhongBan());
    boolean vuotDinhMuc = (quota.getDaDungTrongKy() + tongDeXuat) > quota.getDinhMucKy();

    // Bước 4: Lưu ACID Header + Line Items
    YeuCauResponseDTO res = yeuCauDAM.saveWithDetails(yc);
    res.setVuotDinhMuc(vuotDinhMuc);

    // Bước 5: Gửi thông báo cho Quản lý kho
    emailService.guiThongBao(quota.getEmailQuanLyKho(),
            "Yêu cầu cấp phát mới: " + maYC,
            "Phòng ban: " + dto.getMaPhongBan() + (vuotDinhMuc ? " [CẢNH BÁO VƯỢT ĐỊNH MỨC]" : ""));
    return res;
}
```
**Các ghi chú khác**: Khi `vuotDinhMuc = true`, hệ thống không chặn cứng lập phiếu mà đính kèm cảnh báo đỏ để Quản lý kho xem xét thẩm định tại `UC04`.

---

### Đặc tả `M-04`: `YeuCauCapPhatServiceImpl.pheDuyetYeuCau` *(UC04 — Phạm Duy Hiếu)*

| Trường Đặc tả (Slide 25) | Nội dung Chi tiết |
|:--|:--|
| **Tên phương thức**: `pheDuyetYeuCau` | **Tên lớp**: `YeuCauCapPhatServiceImpl` \| **ID**: `M-04` |
| **Mã thỏa thuận**: `HD-07` | **Lập trình viên**: **Phạm Duy Hiếu (TV3)** \| **Thời hạn**: Tuần 11 |
| **Ngôn ngữ lập trình** | `[ ] Visual Basic   [ ] Smalltalk   [ ] C++   [x] Java (Java 17 / Spring Boot 3)` |
| **Kích hoạt / Sự kiện** | Quản lý kho nhấn **"Phê duyệt Cấp phát"** trên `PheDuyetYeuCauView` gửi `PUT /api/v1/allocations/requests/{maYC}/decision`. |

| Các tham số nhận được: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `maYeuCau: String` | Mã phiếu yêu cầu đang chờ duyệt |
| `duyetDTO: PheDuyetDTO` | Kho xuất, người duyệt và danh sách số lượng duyệt từng vật tư |

| Thông điệp đã gửi & tham số (`TênLớp.TênPhươngThức`) | Kiểu dữ liệu của tham số | Ghi chú |
|:--|:--|:--|
| `YeuCauCapPhatDAM.findByIdWithDetails(maYeuCau)` | `(String)` | Tải phiếu yêu cầu và các dòng chi tiết |
| `TonKhoService.giuChoTonKho(maKho, maVT, slDuyet)` | `(String, String, Integer)` | Khóa dòng `FOR UPDATE`, kiểm tra `BR21`/`BR23`, tăng giữ chỗ |
| `YeuCauCapPhat.pheDuyet(maNVDuyet, ngayDuyet)` | `(String, LocalDateTime)` | Chuyển trạng thái sang `DA_DUYET` |
| `YeuCauCapPhatDAM.updateApprovedRequest(yc)` | `(YeuCauCapPhat)` | Lưu cập nhật phiếu + chi tiết + Audit Log |
| `EmailService.guiThongBao(to, subject, body)` | `(String, String, String)` | Gửi kết quả duyệt tới Phòng ban |

| Tham số trả về: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `Boolean` | `true` nếu duyệt và giữ chỗ thành công |

**Đặc tả giải thuật (`M-04`):**
```java
@Transactional(rollbackFor = Exception.class)
public Boolean pheDuyetYeuCau(String maYeuCau, PheDuyetDTO duyetDTO) {
    // Bước 1: Kiểm tra trạng thái phiếu phải là CHO_DUYET
    YeuCauCapPhat yc = yeuCauDAM.findByIdWithDetails(maYeuCau)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu " + maYeuCau));
    if (yc.getTrangThai() != TrangThaiYeuCau.CHO_DUYET) {
        throw new InvalidStateTransitionException("Chỉ được duyệt phiếu đang ở trạng thái CHO_DUYET");
    }

    int tongSlDuyet = 0;
    // Bước 2: Đối soát từng dòng & giữ chỗ tồn kho (BR21, BR23, BR38)
    for (ChiTietYeuCau ct : yc.getDsChiTiet()) {
        Integer slDuyet = duyetDTO.getSoLuongDuyetCho(ct.getMaVT());
        if (slDuyet == null) slDuyet = 0;
        if (slDuyet < 0 || slDuyet > ct.getSoLuongYeuCau()) {
            throw new BusinessRuleException("BR38: Số lượng duyệt phải nằm trong [0, " + ct.getSoLuongYeuCau() + "]");
        }
        if (slDuyet > 0) {
            // Khóa dòng ton_kho FOR UPDATE; ném InsufficientStockException hoặc LockedException nếu không đủ/khóa kiểm kê
            tonKhoService.giuChoTonKho(duyetDTO.getMaKhoXuat(), ct.getMaVT(), slDuyet);
        }
        ct.setSoLuongDuyet(slDuyet);
        tongSlDuyet += slDuyet;
    }

    if (tongSlDuyet == 0) {
        throw new BusinessRuleException("Tổng số lượng phê duyệt bằng 0; vui lòng dùng thao tác Từ chối (BR37)");
    }

    // Bước 3: Chuyển trạng thái DA_DUYET & lưu CSDL
    yc.pheDuyet(duyetDTO.getMaNVDuyet(), LocalDateTime.now());
    yeuCauDAM.updateApprovedRequest(yc);

    // Bước 4: Thông báo email cho phòng ban & tạo lệnh xuất kho tới Dashboard Thủ kho
    emailService.guiThongBao(yc.getEmailNguoiYeuCau(), "Phiếu " + maYeuCau + " đã được PHÊ DUYỆT",
            "Yêu cầu đã duyệt xuất từ kho " + duyetDTO.getMaKhoXuat());
    return true;
}
```
**Các ghi chú khác**: Cơ chế `giuChoTonKho` giúp tránh trường hợp hai yêu cầu cùng được duyệt cho một lượng tồn khả dụng hữu hạn trước khi Thủ kho kịp xuất kho.

---

### Đặc tả `M-05`: `NhapKhoServiceImpl.taoPhieuNhapKho` *(UC05 — Hoàng Trọng Đức Anh)*

| Trường Đặc tả (Slide 25) | Nội dung Chi tiết |
|:--|:--|
| **Tên phương thức**: `taoPhieuNhapKho` | **Tên lớp**: `NhapKhoServiceImpl` \| **ID**: `M-05` |
| **Mã thỏa thuận**: `HD-09` | **Lập trình viên**: **Hoàng Trọng Đức Anh (TV5)** \| **Thời hạn**: Tuần 11 |
| **Ngôn ngữ lập trình** | `[ ] Visual Basic   [ ] Smalltalk   [ ] C++   [x] Java (Java 17 / Spring Boot 3)` |
| **Kích hoạt / Sự kiện** | Thủ kho nhấn **"Lưu & Xác nhận Nhập"** trên `NhapKhoView` gửi `POST /api/v1/warehouse/imports`. |

| Các tham số nhận được: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `dto: PhieuNhapRequestDTO` | Thông tin phiếu nhập kho, lý do nhập, kho đích/nguồn và danh sách hàng |

| Thông điệp đã gửi & tham số (`TênLớp.TênPhươngThức`) | Kiểu dữ liệu của tham số | Ghi chú |
|:--|:--|:--|
| `PhieuKhoFactory.createPhieuNhap(dto)` | `(PhieuNhapRequestDTO)` | Khởi tạo `PhieuNhapKho` theo Factory Pattern |
| `PhieuNhapKho.themMucNhap(maVT, soLuong, maViTri)` | `(String, Integer, String)` | Khởi tạo `MucNhap` hợp thành (`Creator`) |
| `PhieuNhapDAO.save(pnk)` | `(PhieuNhapKho)` | Lưu Header + Line Items (`phieu_nhap_kho`, `muc_nhap_kho`) |
| `TonKhoService.congTonKho(maKho, maVT, soLuong)` | `(String, String, Integer)` | Tăng tồn kho nguyên tử trong ACID (`BR18`) |
| `TheKhoDAO.appendLedger(entry)` | `(TheKho)` | Ghi bút toán tăng tồn bất biến vào `the_kho` |

| Tham số trả về: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `PhieuNhapResponseDTO` | Thông tin phiếu nhập đã xác nhận (`DA_XAC_NHAN`) kèm mã `PNK-YYYYMMDD-XXX` |

**Đặc tả giải thuật (`M-05`):**
```java
@Transactional(rollbackFor = Exception.class)
public PhieuNhapResponseDTO taoPhieuNhapKho(PhieuNhapRequestDTO dto) {
    // Bước 1: Kiểm tra điều kiện nguồn nhập & điều chuyển nội bộ (BR14, BR25)
    if (dto.getLyDoNhap() == LyDoNhap.CHUYEN_KHO_DEN) {
        if (dto.getMaKhoNguon() == null || dto.getMaKhoNguon().equals(dto.getMaKho())) {
            throw new BusinessRuleException("BR25: Nhập điều chuyển phải có kho nguồn khác kho đích");
        }
        phieuNhapDAO.verifyMatchingTransferExport(dto.getMaKhoNguon(), dto.getMaKho(), dto.getDsMucHang());
    }

    // Bước 2: Dùng Factory tạo đối tượng PhieuNhapKho & thêm các MucNhap (BR15, BR16)
    PhieuNhapKho pnk = phieuKhoFactory.createPhieuNhap(dto);
    for (MucNhapReqDTO item : dto.getDsMucHang()) {
        if (item.getSoLuong() == null || item.getSoLuong() <= 0) {
            throw new BusinessRuleException("BR15: Số lượng thực nhận phải > 0");
        }
        vatTuDAO.assertActiveItem(item.getMaVT()); // Kiểm tra trang_thai = DANG_SU_DUNG (BR16)
        pnk.themMucNhap(item.getMaVT(), item.getSoLuong(), item.getMaViTri());
    }

    // Bước 3: Lưu phiếu & chi tiết phiếu nhập (trang_thai = DA_XAC_NHAN theo BR17)
    phieuNhapDAO.save(pnk);

    // Bước 4: Cộng tồn kho nguyên tử & ghi sổ Thẻ kho (BR18)
    for (MucNhap mn : pnk.getDsMucNhap()) {
        tonKhoService.congTonKho(pnk.getMaKho(), mn.getMaVT(), mn.getSoLuong());
        int tonSauGD = tonKhoService.getCurrentQuantity(pnk.getMaKho(), mn.getMaVT());
        TheKho ledger = TheKho.forImport(pnk.getMaKho(), mn.getMaVT(), pnk.getMaPhieu(),
                mn.getSoLuong(), tonSauGD);
        theKhoDAO.appendLedger(ledger);
    }
    return PhieuNhapResponseDTO.from(pnk);
}
```
**Các ghi chú khác**: Toàn bộ vòng lặp cộng tồn và ghi `TheKho` chạy trong cùng một Transaction PostgreSQL; nếu bất kỳ vật tư nào thuộc kho đang khóa kiểm kê (`BR27`), toàn bộ phiếu nhập được rollback sạch.

---

### Đặc tả `M-06`: `XuatKhoServiceImpl.taoPhieuXuatKho` *(UC06 — Đỗ Duy Đức)*

| Trường Đặc tả (Slide 25) | Nội dung Chi tiết |
|:--|:--|
| **Tên phương thức**: `taoPhieuXuatKho` | **Tên lớp**: `XuatKhoServiceImpl` \| **ID**: `M-06` |
| **Mã thỏa thuận**: `HD-11` | **Lập trình viên**: **Đỗ Duy Đức (TV6)** \| **Thời hạn**: Tuần 11 |
| **Ngôn ngữ lập trình** | `[ ] Visual Basic   [ ] Smalltalk   [ ] C++   [x] Java (Java 17 / Spring Boot 3)` |
| **Kích hoạt / Sự kiện** | Thủ kho nhấn **"Lưu & Xác nhận Xuất"** trên `XuatKhoView` gửi `POST /api/v1/warehouse/exports`. |

| Các tham số nhận được: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `dto: PhieuXuatRequestDTO` | Căn cứ xuất, danh sách thực xuất và đại diện nhận ký bàn giao |

| Thông điệp đã gửi & tham số (`TênLớp.TênPhươngThức`) | Kiểu dữ liệu của tham số | Ghi chú |
|:--|:--|:--|
| `YeuCauCapPhatDAO.findById(maYeuCau)` | `(String)` | Xác thực phiếu yêu cầu ở trạng thái `DA_DUYET` (`BR22`) |
| `PhieuKhoFactory.createPhieuXuat(dto)` | `(PhieuXuatRequestDTO)` | Khởi tạo `PhieuXuatKho` qua Factory Pattern |
| `TonKhoService.truTonKho(maKho, maVT, slXuat)` | `(String, String, Integer)` | Khóa dòng, chống xuất âm (`BR21`), kích hoạt Observer (`BR06`) |
| `PhieuXuatDAO.saveWithHandover(pxk, bbbg)` | `(PhieuXuatKho, BienBanBanGiao)` | Lưu phiếu xuất + chi tiết + biên bản bàn giao 2 bên |
| `TheKhoDAO.appendLedger(entry)` | `(TheKho)` | Ghi bút toán giảm tồn bất biến vào `the_kho` |

| Tham số trả về: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `PhieuXuatResponseDTO` | Thông tin phiếu xuất và mã biên bản bàn giao `BBBG-YYYYMMDD-XXX` |

**Đặc tả giải thuật (`M-06`):**
```java
@Transactional(rollbackFor = Exception.class)
public PhieuXuatResponseDTO taoPhieuXuatKho(PhieuXuatRequestDTO dto) {
    YeuCauCapPhat yeuCau = null;
    // Bước 1: Nếu xuất cấp phát phòng ban, bắt buộc kiểm tra căn cứ DA_DUYET (BR22, BR38)
    if (dto.getLyDoXuat() == LyDoXuat.CAP_PHAT_PHONG_BAN) {
        yeuCau = yeuCauDAO.findById(dto.getMaYeuCau())
                .orElseThrow(() -> new BusinessRuleException("BR22: Phải gắn mã yêu cầu cấp phát hợp lệ"));
        if (yeuCau.getTrangThai() != TrangThaiYeuCau.DA_DUYET) {
            throw new BusinessRuleException("BR22: Chỉ được xuất kho cho yêu cầu ở trạng thái DA_DUYET");
        }
    }

    // Bước 2: Dùng Factory tạo PhieuXuatKho & thêm MucXuat
    PhieuXuatKho pxk = phieuKhoFactory.createPhieuXuat(dto);
    for (MucXuatReqDTO item : dto.getDsMucHang()) {
        if (item.getSoLuongThucXuat() <= 0 || item.getSoLuongThucXuat() > item.getSoLuongYeuCau()) {
            throw new BusinessRuleException("BR38: Số lượng thực xuất không hợp lệ");
        }
        pxk.themMucXuat(item.getMaVT(), item.getSoLuongYeuCau(), item.getSoLuongThucXuat());
    }

    // Bước 3: Lưu phiếu xuất & Biên bản bàn giao ký nhận 2 bên
    BienBanBanGiao bbbg = new BienBanBanGiao(pxk.getMaPhieu(), dto.getMaNVXuat(),
            dto.getMaNVNhan(), dto.getTinhTrangHienVat(), true);
    phieuXuatDAO.saveWithHandover(pxk, bbbg);

    // Bước 4: Trừ tồn kho nguyên tử (BR21, BR23, BR24), giải phóng giữ chỗ & ghi Thẻ kho
    for (MucXuat mx : pxk.getDsMucXuat()) {
        tonKhoService.truTonKho(pxk.getMaKho(), mx.getMaVT(), mx.getSoLuongThucXuat());
        if (yeuCau != null) {
            tonKhoService.giaiPhongGiuCho(pxk.getMaKho(), mx.getMaVT(), mx.getSoLuongYeuCau());
        }
        int tonSauGD = tonKhoService.getCurrentQuantity(pxk.getMaKho(), mx.getMaVT());
        theKhoDAO.appendLedger(TheKho.forExport(pxk.getMaKho(), mx.getMaVT(),
                pxk.getMaPhieu(), -mx.getSoLuongThucXuat(), tonSauGD));
    }

    // Bước 5: Chốt trạng thái yêu cầu cấp phát sang HOAN_THANH
    if (yeuCau != null) {
        yeuCau.setTrangThai(TrangThaiYeuCau.HOAN_THANH);
        yeuCauDAO.update(yeuCau);
    }
    return PhieuXuatResponseDTO.from(pxk, bbbg);
}
```
**Các ghi chú khác**: Khi `tonKhoService.truTonKho(...)` làm `soLuongThucTe <= nguongToiThieu`, Observer `LowStockAlertObserver` tự động phát cảnh báo tồn thấp (đồng bộ View `v_canh_bao_ton_kho`) và gửi email tới Quản lý kho.

---

### Đặc tả `M-07`: `KiemKeServiceImpl.pheDuyetVaCanBangKho` *(UC07 — Hồ Hà An Nam)*

| Trường Đặc tả (Slide 25) | Nội dung Chi tiết |
|:--|:--|
| **Tên phương thức**: `pheDuyetVaCanBangKho` | **Tên lớp**: `KiemKeServiceImpl` \| **ID**: `M-07` |
| **Mã thỏa thuận**: `HD-14` | **Lập trình viên**: **Hồ Hà An Nam (TV7)** \| **Thời hạn**: Tuần 12 |
| **Ngôn ngữ lập trình** | `[ ] Visual Basic   [ ] Smalltalk   [ ] C++   [x] Java (Java 17 / Spring Boot 3)` |
| **Kích hoạt / Sự kiện** | Quản lý kho nhấn **"Phê duyệt & Cân bằng Kho"** trên `KiemKeBaoCaoView` gửi `PUT /api/v1/inventory/audits/{maPhien}/approve`. |

| Các tham số nhận được: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `maPhien: String` | Mã phiên kiểm kê cần chốt duyệt |
| `dsGiaiTrinh: List<MucKiemKeDTO>` | Danh sách kết quả thực tế kèm lý do giải trình sai lệch |
| `maNVDuyet: String` | Mã nhân viên Quản lý kho phê duyệt |

| Thông điệp đã gửi & tham số (`TênLớp.TênPhươngThức`) | Kiểu dữ liệu của tham số | Ghi chú |
|:--|:--|:--|
| `KiemKeDAO.findById(maPhien)` | `(String)` | Tải phiên kiểm kê và các dòng `MucKiemKe` |
| `PhieuNhapDAO.save(pnkCanDoi)` | `(PhieuNhapKho)` | Sinh phiếu nhập cân đối nếu `chenhLech > 0` (`BR29`) |
| `PhieuXuatDAO.save(pxkCanDoi)` | `(PhieuXuatKho)` | Sinh phiếu xuất cân đối nếu `chenhLech < 0` (`BR29`) |
| `TonKhoService.dieuChinhTonKiemKe(maKho, maVT, slThucTe)` | `(String, String, Integer)` | Đồng bộ tồn kho chính thức và mở khóa `dang_khoa_kiem_ke = FALSE` |
| `TheKhoDAO.appendLedger(entry)` | `(TheKho)` | Ghi bút toán `DIEU_CHINH_KIEM_KE` vào `the_kho` |

| Tham số trả về: Kiểu dữ liệu | Ghi chú |
|:--|:--|
| `BaoCaoChenhLechDTO` | Tổng hợp số mục khớp, thừa, thiếu và danh sách phiếu điều chỉnh tự sinh |

**Đặc tả giải thuật (`M-07`):**
```java
@Transactional(rollbackFor = Exception.class)
public BaoCaoChenhLechDTO pheDuyetVaCanBangKho(String maPhien,
        List<MucKiemKeDTO> dsGiaiTrinh, String maNVDuyet) {
    // Bước 1: Kiểm tra phiên kiểm kê hợp lệ
    PhienKiemKe pkk = kiemKeDAO.findById(maPhien)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên kiểm kê " + maPhien));
    if (pkk.getTrangThai() == TrangThaiKiemKe.DA_PHE_DUYET) {
        throw new InvalidStateTransitionException("Phiên kiểm kê đã được phê duyệt trước đó");
    }

    List<MucKiemKe> dsThua = new ArrayList<>();
    List<MucKiemKe> dsThieu = new ArrayList<>();

    // Bước 2: Đối soát sai lệch & bắt buộc giải trình (BR28)
    for (MucKiemKeDTO itemDTO : dsGiaiTrinh) {
        MucKiemKe mkk = pkk.findItem(itemDTO.getMaVT());
        mkk.setSoLuongThucTe(itemDTO.getSoLuongThucTe());
        int chenhLech = mkk.tinhChenhLech(); // soLuongThucTe - soLuongSoSach
        if (chenhLech != 0 && (itemDTO.getLyDoChenhLech() == null || itemDTO.getLyDoChenhLech().isBlank())) {
            throw new BusinessRuleException("BR28: Bắt buộc nhập giải trình cho vật tư chênh lệch " + mkk.getMaVT());
        }
        mkk.setLyDoChenhLech(itemDTO.getLyDoChenhLech());
        if (chenhLech > 0) dsThua.add(mkk);
        else if (chenhLech < 0) dsThieu.add(mkk);
    }

    // Bước 3: Tự động sinh phiếu cân bằng kho & cập nhật Thẻ kho (BR29)
    if (!dsThua.isEmpty()) {
        PhieuNhapKho pnkCanDoi = PhieuNhapKho.taoPhieuCanDoi(pkk.getMaKho(), maNVDuyet, maPhien, dsThua);
        phieuNhapDAO.save(pnkCanDoi);
        for (MucKiemKe m : dsThua) {
            tonKhoService.dieuChinhTonKiemKe(pkk.getMaKho(), m.getMaVT(), m.getSoLuongThucTe());
            theKhoDAO.appendLedger(TheKho.forAuditAdjust(pkk.getMaKho(), m.getMaVT(),
                    pnkCanDoi.getMaPhieu(), null, m.getChenhLech(), m.getSoLuongThucTe()));
        }
    }
    if (!dsThieu.isEmpty()) {
        PhieuXuatKho pxkCanDoi = PhieuXuatKho.taoPhieuCanDoi(pkk.getMaKho(), maNVDuyet, maPhien, dsThieu);
        phieuXuatDAO.save(pxkCanDoi);
        for (MucKiemKe m : dsThieu) {
            tonKhoService.dieuChinhTonKiemKe(pkk.getMaKho(), m.getMaVT(), m.getSoLuongThucTe());
            theKhoDAO.appendLedger(TheKho.forAuditAdjust(pkk.getMaKho(), m.getMaVT(),
                    null, pxkCanDoi.getMaPhieu(), m.getChenhLech(), m.getSoLuongThucTe()));
        }
    }

    // Bước 4: Mở khóa giao dịch cho toàn bộ phạm vi kho & đóng phiên kiểm kê
    tonKhoService.moKhoaKiemKeKho(pkk.getMaKho());
    pkk.dongPhienKiemKe(TrangThaiKiemKe.DA_PHE_DUYET, LocalDateTime.now());
    kiemKeDAO.update(pkk);
    return BaoCaoChenhLechDTO.from(pkk, dsThua, dsThieu);
}
```
**Các ghi chú khác**: Bảo toàn tính nguyên tử ACID; nếu xảy ra lỗi ở bước sinh phiếu cân bằng, toàn bộ khóa `dang_khoa_kiem_ke = TRUE` được giữ nguyên để không rò rỉ giao dịch kho trong trạng thái sai lệch.

---

## Phần 3 — 06 Bất biến OCL (Object Constraint Language Invariants)

Theo quy chuẩn biểu diễn bất biến tại **Slides 21–22 (`20222-Ch05-ThietKeLop.pdf`)**, cần phân biệt rạch ròi hai hệ thống ký hiệu quy tắc trong toàn bộ hồ sơ Nhóm 8:
- **`DI-01`..`DI-06` (Domain Invariants — Bất biến Mô hình Lĩnh vực)**: 06 ràng buộc trạng thái bất biến trên thực thể miền (`05-domain-class-diagram.md` Mục 4).
- **`BR01`..`BR41` (Functional Business Rules — Quy tắc Nghiệp vụ Chức năng)**: 41 quy tắc kiểm soát thao tác nghiệp vụ trong Mô hình Chức năng (`17-functional-model.md` Mục 6; ví dụ `BR01` là băm BCrypt, `BR05` là mỗi vật tư thuộc đúng 1 danh mục lá).

| Mã Bất biến Miền (`DI`) | Tên Bất biến Lĩnh vực | Lớp chịu ràng buộc | Ánh xạ Quy tắc Chức năng (`BR01`..`BR41`) |
|:---:|:---|:---|:---|
| **`DI-01`** | Bất biến Chống xuất âm & Giữ chỗ tồn kho | `TonKho` | `BR21`, `BR24` |
| **`DI-02`** | Bất biến Khóa giao dịch khi Kiểm kê | `TonKho`, `PhienKiemKe` | `BR23`, `BR26`, `BR27` |
| **`DI-03`** | Bất biến Căn cứ Yêu cầu & Phê duyệt Xuất kho | `YeuCauCapPhat`, `PhieuXuatKho` | `BR22`, `BR33`, `BR37`, `BR38` |
| **`DI-04`** | Bất biến Định mức Kỳ Phòng ban *(đơn vị quy chuẩn định mức kỳ)* | `PhongBan`, `YeuCauCapPhat` | `BR34`, `BR35` |
| **`DI-05`** | Bất biến Thẻ kho *(Sổ cái Append-only & XOR chứng từ)* | `TheKho` | `BR18`, `BR41` |
| **`DI-06`** | Bất biến Cân bằng Kiểm kê & Giải trình Sai lệch | `MucKiemKe`, `PhienKiemKe` | `BR28`, `BR29` |

Định nghĩa chính thức **06 ràng buộc bất biến OCL** trên các lớp thực thể cốt lõi:

```ocl
-- 1. Bất biến lớp TonKho: Chống tồn âm, quản lý giữ chỗ và suy diễn tồn khả dụng (DI-01, BR21)
context TonKho
inv TonKhoKhongAmVaGiuChoHopLe:
    self.soLuong >= 0 and
    self.soLuongDaGiuCho >= 0 and
    self.soLuongDaGiuCho <= self.soLuong

context TonKho::layTonKhaDung(): Integer
derive: self.soLuong - self.soLuongDaGiuCho

-- 2. Bất biến lớp YeuCauCapPhat: Tính toàn vẹn trạng thái và lý do từ chối bắt buộc (DI-03, BR33, BR37)
context YeuCauCapPhat
inv TrangThaiVaLyDoHopLe:
    (self.mucDichSuDung <> null and self.mucDichSuDung.size() > 0) and
    self.dsChiTiet->size() >= 1 and
    (self.trangThai = TrangThaiYeuCau::TU_CHOI implies
        (self.lyDoTuChoi <> null and self.lyDoTuChoi.size() > 0)) and
    (self.trangThai = TrangThaiYeuCau::DA_DUYET implies
        (self.ngayDuyet <> null and self.ngayDuyet >= self.ngayYeuCau))

-- 3. Bất biến lớp ChiTietYeuCau: Giới hạn số lượng yêu cầu & duyệt (DI-04, BR34, BR38)
context ChiTietYeuCau
inv SoLuongYeuCauVaDuyetHopLe:
    self.soLuongYeuCau > 0 and
    self.soLuongDuyet >= 0 and
    self.soLuongDuyet <= self.soLuongYeuCau

-- 4. Bất biến lớp PhieuXuatKho: Căn cứ cấp phát đã duyệt & chống xuất vượt yêu cầu (DI-03, BR22, BR38)
context PhieuXuatKho
inv CanCuXuatVaMucXuatHopLe:
    (self.lyDoXuat = LyDoXuat::CAP_PHAT_PHONG_BAN implies
        (self.yeuCauCanCu <> null and
         self.yeuCauCanCu.trangThai = TrangThaiYeuCau::DA_DUYET and
         self.maPhongBanNhan <> null)) and
    self.dsMucXuat->forAll(mx |
        mx.soLuongYeuCau > 0 and
        mx.soLuongThucXuat >= 0 and
        mx.soLuongThucXuat <= mx.soLuongYeuCau)

-- 5. Bất biến lớp TheKho: Bút toán sổ cái bất biến trỏ loại trừ XOR chứng từ gốc (DI-05 - Bất biến Thẻ kho, BR18, BR41)
context TheKho
inv ButToanTheKhoBatBien:
    self.soLuongBienDong <> 0 and
    self.tonLuyKeSauGD >= 0 and
    ((self.maPhieuNhap <> null and self.maPhieuXuat = null) or
     (self.maPhieuNhap = null and self.maPhieuXuat <> null))

-- 6. Bất biến lớp MucKiemKe: Công thức sai lệch và giải trình bắt buộc khi lệch (DI-06, BR28, BR29)
context MucKiemKe
inv DoiSoatSaiLechKiemKe:
    self.soLuongSoSach >= 0 and
    self.soLuongThucTe >= 0 and
    self.chenhLech = self.soLuongThucTe - self.soLuongSoSach and
    (self.chenhLech <> 0 implies
        (self.lyDoChenhLech <> null and self.lyDoChenhLech.size() > 0))
```

---

## Phần 4 — Đánh giá Chỉ số Chất lượng Thiết kế (`20222-Ch05-ThietKeLop.pdf`, Slides 27–73)

### 4.1 Tính Ghép nối (Coupling) & Quy tắc Demeter (Slides 28–34)
1. **Ghép nối tương tác (Interaction Coupling)**:
   - Thiết kế hướng tới mức **Ghép nối Dữ liệu (Data Coupling)** và **Ghép nối Dấu ấn tối thiểu (Stamp Coupling qua DTO)**: các `Controller` truyền DTO chuyên biệt (`PhieuNhapRequestDTO`, `PheDuyetDTO`) sang `Service` thay vì truyền tham số kiểu `Object` tổng quát hay biến điều khiển cờ booleans (**tránh Control Coupling**, ngoại trừ tách riêng 2 phương thức `pheDuyetYeuCau` và `tuChoiYeuCau`).
   - Hoàn toàn **không có Common/Global Coupling** hay **Content/Pathological Coupling**: mọi thuộc tính Entity đều `private`/`protected` với truy cập đóng gói qua getter/setter và phương thức nghiệp vụ.
2. **Ghép nối kế thừa (Inheritance Coupling — Slide 33)**:
   - Cây kế thừa `PhieuKho` $\rightarrow$ (`PhieuNhapKho`, `PhieuXuatKho`) và `TonKhoSubject` $\rightarrow$ `TonKhoServiceImpl` duy trì đúng quan hệ ngữ nghĩa *"a-kind-of"* và nguyên lý khả thay Liskov.
3. **Áp dụng Quy tắc Demeter (Law of Demeter — Slide 29)**:
   - Một phương thức chỉ gửi thông điệp tới: (1) chính nó, (2) thuộc tính của nó, (3) tham số truyền vào, (4) đối tượng do nó tạo ra, (5) thành phần toàn cục hợp lệ.
   - **Minh họa tuân thủ**: Trong `YeuCauCapPhatController`, controller KHÔNG gọi chuỗi xuyên tầng `yeuCauService.getYeuCauDAO().update(...)` (như lỗi đã sửa ở dòng 235 DCD cũ), mà chỉ gọi trực tiếp thuộc tính `yeuCauService.pheDuyetYeuCau(...)`. Tương tự, `XuatKhoServiceImpl` không chạm trực tiếp vào `tonKhoDAO` hay `emailService` bên trong `TonKhoServiceImpl`, mà chỉ gửi thông điệp tới `tonKhoService.truTonKho(...)`.

### 4.2 Tính Thống nhất (Cohesion — Slides 35–44)
1. **Thống nhất phương thức (Method Cohesion — Slides 36–37)**:
   - Các phương thức lõi được tách đạt mức cao nhất (**Thống nhất Chức năng / Functional Cohesion** và **Tuần tự / Sequential Cohesion**): ví dụ `TonKhoServiceImpl.truTonKho(...)` chỉ làm nhiệm vụ trừ tồn + kích hoạt cảnh báo ngưỡng; `VatTuServiceImpl.luuDanhMucVatTu(...)` chỉ kiểm tra chu trình và lưu danh mục. Tránh hoàn toàn Thống nhất Lô-gic (`Logical`) hay Ngẫu nhiên (`Coincidental`).
2. **Thống nhất lớp (Class Cohesion — Slides 38–44)**:
   - Các lớp Entity và Service đạt mức **Lý tưởng (Ideal Cohesion)**:
     - **Tránh Hỗn hợp vai trò (Mixed-Role)**: Tách `TaiKhoan` (xác thực/RBAC) khỏi `NhanVien` (hồ sơ nhân sự), tách `TonKho` khỏi `VatTu` và `Kho`.
     - **Tránh Hỗn hợp lĩnh vực (Mixed-Domain)**: Không đặt logic gửi email SMTP hay câu lệnh SQL JDBC vào trong các lớp miền (`PhieuXuatKho`, `YeuCauCapPhat`); toàn bộ I/O đặt ở tầng `DAM/DAO` và `EmailService`.
     - **Tránh Hỗn hợp đối tượng (Mixed-Instance)**: Tách biệt rõ `PhieuNhapKho` (chỉ có `lyDoNhap`, `maKhoNguon`) và `PhieuXuatKho` (chỉ có `lyDoXuat`, `maYeuCau`, `maPhongBanNhan`), không gom thành một lớp phình to chứa nhiều thuộc tính `NULL`.

### 4.3 Tính Đồng sinh (Connascence — 5 Loại, Slides 45–53)
Theo chuẩn **Page-Jones (Slides 45–48)**, hệ thống đánh giá và kiểm soát **5 loại đồng sinh** trên 3 mức đóng gói (Câu lệnh, Phương thức, Lớp):

| Loại Đồng sinh (Slide 48) | Biểu hiện cụ thể trong Hệ thống Internal WMS | Biện pháp kiểm soát chất lượng thiết kế |
|:---|:---|:---|
| **1. Đồng sinh Tên (Name)** | `XuatKhoServiceImpl` gọi `PhieuKhoFactory.createPhieuXuat(...)` và truy xuất trường DTO `dto.getMaYeuCau()`. | Cô lập trong phạm vi Interface/DTO ổn định; mọi tên cột DB (`vat_tu.ma_vt`) được che giấu bên trong lớp `VatTuDAM`. |
| **2. Đồng sinh Kiểu/Lớp (Type/Class)** | `ChiTietYeuCau.soLuongDuyet` kiểu `Integer`, `TonKho.dangKhoaKiemKe` kiểu `Boolean`, `trangThai` dùng `Enum` chuẩn. | Dùng `Enum` tường minh (`LyDoNhap`, `LyDoXuat`, `TrangThaiYeuCau`) để trình biên dịch Java kiểm tra tĩnh ngay lúc compile. |
| **3. Đồng sinh Quy ước/Ý nghĩa (Convention)** | Quy ước giá trị trả về của `MucKiemKe.tinhChenhLech()`: `> 0` là thừa, `< 0` là thiếu, `= 0` là khớp; trong `TheKho`, số âm là xuất, số dương là nhập. | Đóng gói quy ước vào phương thức đặt tên tường minh (`forImport`, `forExport`, `tinhChenhLech`) và chú thích bất biến OCL rõ ràng. |
| **4. Đồng sinh Giải thuật (Algorithm)** | Thuật toán băm mật khẩu khi cấp tài khoản (`UC01` — `BCryptPasswordEncoder`) phải khớp thuật toán kiểm tra khi đăng nhập; công thức XNT ở `TheKho` phải khớp báo cáo `UC07`. | Tập trung thuật toán dùng chung vào một lớp duy nhất (`PasswordEncoder` Bean, `TheKho` ledger) — tránh trùng lặp logic. |
| **5. Đồng sinh Vị trí (Position)** | Thứ tự tham số trong hàm `TonKhoService.truTonKho(String maKho, String maVT, Integer soLuong)` hoặc thứ tự cột `PreparedStatement.setString(1..N)` trong `VatTuDAM`. | Sử dụng tham số định danh qua Request DTO đối với các phương thức nhiều trường (`PhieuNhapRequestDTO`, `TaoTaiKhoanDTO`) để giảm phụ thuộc thứ tự vị trí. |

> **Nguyên tắc tối ưu (Slide 46)**: Tối đa hóa đồng sinh *bên trong* ranh giới đóng gói của từng lớp (`VatTuDAM`, `PhieuNhapKho`) và cực tiểu hóa đồng sinh *giữa* các gói thông qua giao diện (`Service`, `DAO`).

### 4.4 Tổng kết Tuân thủ 5 Nguyên lý SOLID & Dependency Injection (Slides 55–73)
| Nguyên lý | Cách hiện thực trong Kiến trúc Nhóm 8 |
|:---|:---|
| **S — Single Responsibility** | Mỗi tầng & lớp đảm nhận 1 lý do thay đổi duy nhất: `Controller` (HTTP/Validation), `ServiceImpl` (Nghiệp vụ/Transaction), `DAM/DAO` (PostgreSQL SQL), `LowStockAlertObserver` (Cảnh báo tồn thấp). |
| **O — Open/Closed** | Khi bổ sung kênh cảnh báo mới (ví dụ Webhook/SMS) hoặc loại phiếu mới, chỉ cần thêm lớp implement `TonKhoObserver` hoặc mở rộng `PhieuKhoFactory` mà không sửa mã nguồn lõi `TonKhoServiceImpl`. |
| **L — Liskov Substitution** | `PhieuNhapKho` và `PhieuXuatKho` thay thế hoàn toàn lớp cơ sở `PhieuKho` mà không phá vỡ bất kỳ bất biến hay hành vi nào của lớp cha. |
| **I — Interface Segregation** | Tách 8 interface DAO nhỏ (`AuthDAO`, `VatTuDAO`, `YeuCauCapPhatDAO`, `PhieuNhapDAO`, `PhieuXuatDAO`, `TonKhoDAO`, `KiemKeDAO`, `TheKhoDAO`) thay vì 1 interface khổng lồ. |
| **D — Dependency Inversion & DI** | Tất cả `Controller` và `ServiceImpl` chỉ phụ thuộc vào `interface` (`AuthService`, `TonKhoService`, `EmailService`, `*DAO`) và được tiêm phụ thuộc qua **Constructor Injection** của Spring Boot, bảo đảm ghép nối lỏng và khả năng Unit Test 100% với Mockito. |
