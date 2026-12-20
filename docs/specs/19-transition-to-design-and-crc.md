# 19 - Chuyển sang Thiết kế, Bộ Thẻ CRC & Kiểm chứng Cân bằng Mô hình (Transition to Design, CRC Cards & Model Balancing)

> **Học phần**: IT3120 - Phân tích và Thiết kế Hệ thống Thông tin — Đại học Bách Khoa Hà Nội (HUST)  
> **Đề tài**: Hệ thống Quản lý Vật tư và Kho hàng Nội bộ Tổ chức (Internal WMS — Nhóm 8)  
> **Tài liệu chuẩn tham chiếu**: `20222-ChuyenSangThietKe.pdf` (Slides 5–23), `20222-Ch05-ThietKeLop.pdf` (Slide 20), `CRC_vi.odt`  
> **Phạm vi nghiệp vụ**: Quản lý vật tư, nhập/xuất/điều chuyển, cấp phát và kiểm kê kho **nội bộ tổ chức** — **KHÔNG CÓ MUA BÁN THƯƠNG MẠI**.

---

## Phần 1 — Bộ Thẻ CRC (12 Lớp Lĩnh vực Cốt lõi)

Theo mẫu chuẩn **`CRC_vi.odt`** và **Slide 20 (`20222-Ch05-ThietKeLop.pdf`)**, mỗi thẻ CRC (Class–Responsibility–Collaboration) gồm **Mặt trước** (định danh, mô tả, ca sử dụng, trách nhiệm, đối tác) và **Mặt sau** (thuộc tính kèm biểu diễn bất biến `{...}`, và các mối quan hệ: Khái quát hóa / Tổng hợp / Khác). Bộ **12 thẻ CRC** dưới đây bao phủ đầy đủ **07 Ca sử dụng cốt lõi (`UC01`–`UC07`)**.

### Thẻ CRC-01: `TaiKhoan`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `TaiKhoan` | **ID**: `CRC-01` \| **Kiểu**: Cụ thể, Lĩnh vực |
| **Mô tả**: Biểu diễn tài khoản truy cập hệ thống của cán bộ/nhân viên và tập vai trò RBAC được cấp phát | **Ca sử dụng liên quan**: `UC01` |
| **Các trách nhiệm** | **Các đối tác** |
| - Kiểm tra khớp mật khẩu băm BCrypt (`BR01`)<br>- Đổi mật khẩu bắt buộc ở lần đăng nhập đầu (`BR40`)<br>- Đếm số lần sai và khóa tạm thời tài khoản (`BR03`)<br>- Gán/thu hồi danh sách vai trò RBAC (`BR02`)<br>- Ghi nhận mốc thời gian truy cập gần nhất | - `NhanVien`<br>- `VaiTro`<br>- `NhatKyKiemToan` |

**Mặt sau (`TaiKhoan`):**
- **Các thuộc tính**:
  - `tenDangNhap: String` `{tenDangNhap <> null and tenDangNhap.size() >= 4}`
  - `matKhauHash: String` `{bắt buộc mã hóa BCrypt, không lưu plaintext}`
  - `nhanVien: NhanVien`
  - `maNV: String` `{maNV = nhanVien.getMaNV()}`
  - `trangThai: TrangThaiTaiKhoan` `{HOAT_DONG | TAM_KHOA | CHO_KICH_HOAT}`
  - `lanDangNhapCuoi: LocalDateTime`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Không có.
  - *Tổng hợp (Có các phần)*: `TaiKhoan` *(1)* $\leftrightarrow$ *(1..\*)* `VaiTro` (liên kết phân quyền), `TaiKhoan` *(1)* $\rightarrow$ *(\*)* `NhatKyKiemToan`.
  - *Các mối liên quan khác*: Liên kết 1-1 (`0..1` $\leftrightarrow$ `1`) với `NhanVien`.

---

### Thẻ CRC-02: `NhanVien`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `NhanVien` | **ID**: `CRC-02` \| **Kiểu**: Cụ thể, Lĩnh vực |
| **Mô tả**: Biểu diễn hồ sơ cán bộ, nhân viên trong tổ chức tham gia lập yêu cầu, duyệt, thủ kho hoặc kiểm kê | **Ca sử dụng liên quan**: `UC01`, `UC03`, `UC04`, `UC05`, `UC06`, `UC07` |
| **Các trách nhiệm** | **Các đối tác** |
| - Cung cấp thông tin chi tiết nhân sự và đơn vị công tác<br>- Xác thực tính duy nhất của CCCD và Email (`BR39`)<br>- Chuyển trạng thái công tác (không xóa vật lý khi đã có giao dịch) | - `PhongBan`<br>- `TaiKhoan`<br>- `Kho`<br>- `YeuCauCapPhat`<br>- `PhieuNhapKho`, `PhieuXuatKho`, `PhienKiemKe` |

**Mặt sau (`NhanVien`):**
- **Các thuộc tính**:
  - `maNV: String` `{duy nhất toàn hệ thống}`
  - `hoTen: String`
  - `cccd: String` `{duy nhất theo BR39}`
  - `email: String` `{duy nhất theo BR39}`
  - `dienThoai: String`, `chucVu: String`
  - `phongBan: PhongBan`
  - `maPhongBan: String` `{maPhongBan = phongBan.getMaPhongBan()}`
  - `trangThai: String` `{DANG_LAM_VIEC | NGHI_VIEC | TAM_NGHI}`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Không có.
  - *Tổng hợp (Có các phần)*: Không có.
  - *Các mối liên quan khác*: Trực thuộc `PhongBan` (`*..1`), sở hữu `TaiKhoan` (`1..0..1`), phụ trách quản lý `Kho` (`1..*`), lập/duyệt các giao dịch `YeuCauCapPhat`, `PhieuNhapKho`, `PhieuXuatKho`, `PhienKiemKe`.

---

### Thẻ CRC-03: `PhongBan`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `PhongBan` | **ID**: `CRC-03` \| **Kiểu**: Cụ thể, Lĩnh vực |
| **Mô tả**: Biểu diễn phòng ban, khoa/viện hoặc đơn vị nội bộ thụ hưởng cấp phát vật tư trong tổ chức | **Ca sử dụng liên quan**: `UC01`, `UC03`, `UC04`, `UC05`, `UC06` |
| **Các trách nhiệm** | **Các đối tác** |
| - Lưu trữ thông tin cơ cấu tổ chức (`BR30`, `BR31`)<br>- Kiểm tra hạn mức định mức cấp phát kỳ còn lại (`BR35`)<br>- Cung cấp danh sách nhân viên trực thuộc và lịch sử cấp phát | - `NhanVien`<br>- `YeuCauCapPhat`<br>- `PhieuNhapKho`<br>- `PhieuXuatKho` |

**Mặt sau (`PhongBan`):**
- **Các thuộc tính**:
  - `maPhongBan: String` `{duy nhất theo BR30}`
  - `tenPhongBan: String`
  - `dienThoai: String`, `diaDiem: String`
  - `hanMucKy: Double` `{hanMucKy >= 0 — hạn mức cấp phát nội bộ trong kỳ tính theo đơn vị quy chuẩn định mức kỳ, không phải giá mua bán thương mại}`
  - `luongDaDungTrongKy: Double` `{luongDaDungTrongKy >= 0 — tổng đơn vị quy chuẩn định mức kỳ đã sử dụng}`
  - `trangThai: String` `{HOAT_DONG | NGUNG_HOAT_DONG}`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Không có.
  - *Tổng hợp (Có các phần)*: Không có.
  - *Các mối liên quan khác*: Quản lý `NhanVien` (`1..*`), lập `YeuCauCapPhat` (`1..*`), giao hàng hoàn nhập ở `PhieuNhapKho` (`0..1..*`), nhận cấp phát ở `PhieuXuatKho` (`0..1..*`).

---

### Thẻ CRC-04: `DanhMuc`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `DanhMuc` | **ID**: `CRC-04` \| **Kiểu**: Cụ thể, Lĩnh vực |
| **Mô tả**: Biểu diễn nút phân loại trong cây danh mục vật tư, thiết bị đa tầng (nhóm cha – nhóm con) | **Ca sử dụng liên quan**: `UC02` |
| **Các trách nhiệm** | **Các đối tác** |
| - Truy xuất danh sách các danh mục con trực thuộc<br>- Kiểm tra tránh tạo chu trình lặp vô hạn trên cây (`BR11`)<br>- Kiểm tra tính duy nhất của tên trong cùng cấp cha (`BR10`)<br>- Ngăn xóa danh mục còn vật tư hoặc danh mục con (`BR12`) | - `DanhMuc` (tự tham chiếu)<br>- `VatTu` |

**Mặt sau (`DanhMuc`):**
- **Các thuộc tính**:
  - `maDanhMuc: String` `{duy nhất}`
  - `tenDanhMuc: String` `{duy nhất trong cùng maDanhMucCha}`
  - `moTa: String`
  - `danhMucCha: DanhMuc`
  - `maDanhMucCha: String` `{maDanhMucCha = danhMucCha.getMaDanhMuc(); maDanhMucCha <> maDanhMuc}`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Không có.
  - *Tổng hợp (Có các phần)*: Quan hệ đệ quy phân cấp `DanhMuc` *(0..1)* $\rightarrow$ *(\*)* `DanhMuc`.
  - *Các mối liên quan khác*: Phân loại `VatTu` (`1..*`).

---

### Thẻ CRC-05: `VatTu`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `VatTu` *(Bảng: `vat_tu`)* | **ID**: `CRC-05` \| **Kiểu**: Cụ thể, Lĩnh vực |
| **Mô tả**: Biểu diễn hồ sơ vật tư, công cụ dụng cụ, trang thiết bị lưu hành nội bộ (không mang thuộc tính giá bán thương mại) | **Ca sử dụng liên quan**: `UC02`, `UC03`, `UC04`, `UC05`, `UC06`, `UC07` |
| **Các trách nhiệm** | **Các đối tác** |
| - Cung cấp thông số kỹ thuật và đơn vị tính chuẩn<br>- Cập nhật thông số kỹ thuật và ngưỡng tồn tối thiểu (`BR06`, `BR07`)<br>- Kiểm tra trạng thái lưu hành trước khi nhập/xuất (`BR16`)<br>- Kiểm tra điều kiện phát cảnh báo tồn an toàn (`BR06`) | - `DanhMuc`<br>- `TonKho`<br>- `ChiTietYeuCau`<br>- `MucNhapKho`, `MucXuatKho`, `MucKiemKe`<br>- `TheKho` |

**Mặt sau (`VatTu`):**
- **Các thuộc tính**:
  - `maVT: String` `{duy nhất theo BR04; bất biến sau khi có giao dịch theo BR07}`
  - `tenVT: String`, `donViTinh: String`, `quyCach: String`
  - `danhMuc: DanhMuc`
  - `maDanhMuc: String` `{maDanhMuc = danhMuc.getMaDanhMuc()}`
  - `trangThai: TrangThaiVT` `{DU_THAO | DANG_SU_DUNG | TAM_KHOA_KIEM_KE | NGUNG_SU_DUNG | CHO_THANH_LY}`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Không có.
  - *Tổng hợp (Có các phần)*: Không có.
  - *Các mối liên quan khác*: Thuộc `DanhMuc` (`*..1`), theo dõi số lượng tại `TonKho` (`1..*`), xuất hiện trong `ChiTietYeuCau`, `MucNhapKho`, `MucXuatKho`, `MucKiemKe`, `TheKho`.

---

### Thẻ CRC-06: `Kho`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `Kho` | **ID**: `CRC-06` \| **Kiểu**: Cụ thể, Lĩnh vực |
| **Mô tả**: Biểu diễn địa điểm kho lưu trữ vật tư, thiết bị vật lý trực thuộc tổ chức | **Ca sử dụng liên quan**: `UC02`, `UC04`, `UC05`, `UC06`, `UC07` |
| **Các trách nhiệm** | **Các đối tác** |
| - Quản lý cấu trúc các vị trí kệ/tầng/khu vực trực thuộc<br>- Cung cấp danh sách tồn kho theo từng mặt hàng<br>- Kiểm tra kho có đang mở phiên kiểm kê hay không (`BR26`, `BR27`) | - `ViTriKho`<br>- `NhanVien` (Quản lý kho)<br>- `TonKho`<br>- `PhieuNhapKho`, `PhieuXuatKho`, `PhienKiemKe`, `TheKho` |

**Mặt sau (`Kho`):**
- **Các thuộc tính**:
  - `maKho: String` `{duy nhất}`
  - `tenKho: String`, `diaChi: String`, `soDienThoai: String`
  - `quanLyKho: NhanVien`
  - `maQuanLy: String` `{maQuanLy = quanLyKho.getMaNV()}`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Không có.
  - *Tổng hợp (Có các phần)*: Hợp thành mạnh `Kho` *(1)* $\blacklozenge$-- *(1..\*)* `ViTriKho`.
  - *Các mối liên quan khác*: Quản lý bởi `NhanVien`, có tồn kho `TonKho`, phát sinh chứng từ `PhieuNhapKho`, `PhieuXuatKho`, `PhienKiemKe`, `TheKho`.

---

### Thẻ CRC-07: `TonKho`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `TonKho` | **ID**: `CRC-07` \| **Kiểu**: Cụ thể, Lớp liên kết (Association Class) |
| **Mô tả**: Biểu diễn số lượng vật tư hiện có và số lượng đã giữ chỗ của một `VatTu` tại một `Kho` cụ thể | **Ca sử dụng liên quan**: `UC02`, `UC04`, `UC05`, `UC06`, `UC07` |
| **Các trách nhiệm** | **Các đối tác** |
| - Tính tồn kho khả dụng (`layTonKhaDung()`)<br>- Thực hiện tăng tồn kho nguyên tử khi nhập kho (`BR18`)<br>- Kiểm tra chống xuất âm & khóa kiểm kê (`BR21`, `BR23`) và giảm tồn (`BR24`)<br>- Giữ chỗ tồn khi duyệt yêu cầu (`UC04`) và phát sự kiện cảnh báo khi tồn $\le$ ngưỡng | - `Kho`<br>- `VatTu`<br>- `TheKho`<br>- `CanhBaoTonKho` |

**Mặt sau (`TonKho`):**
- **Các thuộc tính**:
  - `kho: Kho`, `maKho: String` `{maKho = kho.getMaKho()}`
  - `vatTu: VatTu`, `maVT: String` `{maVT = vatTu.getMaVT()}`
  - `soLuongThucTe: Integer` `{soLuongThucTe >= 0}`
  - `soLuongDaGiuCho: Integer` `{0 <= soLuongDaGiuCho <= soLuongThucTe}`
  - `nguongToiThieu: Integer`, `nguongToiDa: Integer` `{0 <= nguongToiThieu < nguongToiDa — INV-04}`
  - `/tonKhaDung: Integer` `{tonKhaDung = soLuongThucTe - soLuongDaGiuCho >= 0 — INV-05}`
  - `dangKhoaKiemKe: Boolean` `{khi TRUE: đình chỉ mọi giao dịch tăng/giảm}`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Không có.
  - *Tổng hợp (Có các phần)*: Không có.
  - *Các mối liên quan khác*: Lớp liên kết giữa `Kho` và `VatTu`; ghi nhận sang `TheKho` và sinh `CanhBaoTonKho` (`1..0..*`).

---

### Thẻ CRC-08: `YeuCauCapPhat`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `YeuCauCapPhat` | **ID**: `CRC-08` \| **Kiểu**: Cụ thể, Lĩnh vực (Giao dịch) |
| **Mô tả**: Biểu diễn phiếu đề nghị cấp phát vật tư/thiết bị từ một phòng ban nội bộ gửi Quản lý kho thẩm định | **Ca sử dụng liên quan**: `UC03`, `UC04`, `UC06` |
| **Các trách nhiệm** | **Các đối tác** |
| - Khởi tạo và tính tổng số lượng vật tư đề nghị (`BR32`–`BR34`)<br>- Gửi yêu cầu sang trạng thái `CHO_DUYET` và kích hoạt thông báo<br>- Xử lý thẩm định phê duyệt toàn phần/một phần (`DA_DUYET`) hoặc từ chối (`TU_CHOI` kèm lý do bắt buộc theo `BR37`)<br>- Cập nhật trạng thái `HOAN_THANH` sau khi xuất kho bàn giao | - `PhongBan`<br>- `NhanVien` (người lập & người duyệt)<br>- `ChiTietYeuCau`<br>- `PhieuXuatKho` |

**Mặt sau (`YeuCauCapPhat`):**
- **Các thuộc tính**:
  - `maYeuCau: String` `{định dạng YC-YYYYMMDD-XXX, duy nhất theo BR32}`
  - `phongBan: PhongBan`, `maPhongBan: String` `{maPhongBan = phongBan.getMaPhongBan()}`
  - `ngayYeuCau: LocalDateTime`, `ngayDuyet: LocalDateTime` `{ngayDuyet >= ngayYeuCau}`
  - `mucDichSuDung: String` `{bắt buộc khác rỗng theo BR33}`
  - `lyDoTuChoi: String` `{bắt buộc khác rỗng khi trangThai = TU_CHOI theo BR37}`
  - `trangThai: TrangThaiYeuCau` `{MOI_TAO | CHO_DUYET | DA_DUYET | TU_CHOI | DANG_XUAT_KHO | HOAN_THANH | DA_HUY}`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Không có.
  - *Tổng hợp (Có các phần)*: Hợp thành mạnh `YeuCauCapPhat` *(1)* $\blacklozenge$-- *(1..\*)* `ChiTietYeuCau`.
  - *Các mối liên quan khác*: Liên kết với `PhongBan`, `NhanVien` (lập/duyệt) và làm căn cứ sinh `PhieuXuatKho` (`0..1..0..1`).

---

### Thẻ CRC-09: `PhieuNhapKho`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `PhieuNhapKho` | **ID**: `CRC-09` \| **Kiểu**: Cụ thể, Lĩnh vực (Kế thừa `PhieuKho`) |
| **Mô tả**: Biểu diễn chứng từ nhập vật tư vào kho từ phân bổ cấp trên, thu hồi phòng ban, điều chuyển kho đến hoặc cân đối kiểm kê | **Ca sử dụng liên quan**: `UC05`, `UC07` |
| **Các trách nhiệm** | **Các đối tác** |
| - Thêm dòng vật tư thực nhận kèm chỉ định vị trí kệ kho (`BR15`, `BR16`)<br>- Kiểm tra hợp lệ nguồn giao/kho nguồn khi điều chuyển (`BR14`, `BR25`)<br>- Xác nhận phiếu nhập (`DA_XAC_NHAN`), khóa sửa số lượng (`BR17`) và kích hoạt cộng `TonKho` + ghi `TheKho` | - `PhieuKho` (lớp cha)<br>- `Kho` (đích & nguồn)<br>- `NhanVien` (thủ kho)<br>- `PhongBan` (hoàn nhập)<br>- `MucNhapKho`<br>- `TheKho` |

**Mặt sau (`PhieuNhapKho`):**
- **Các thuộc tính**:
  - *(Kế thừa từ `PhieuKho`)*: `maPhieu: String` `{PNK-YYYYMMDD-XXX, BR13}`, `ngayLap: LocalDateTime`, `maKho: String`, `maNhanVien: String`, `ghiChu: String`
  - `lyDoNhap: LyDoNhap` `{PHAN_BO_CAP_TREN | HOAN_NHAP_PHONG_BAN | CHUYEN_KHO_DEN | CAN_DOI_KIEM_KE}`
  - `maKhoNguon: String` `{bắt buộc khi lyDoNhap = CHUYEN_KHO_DEN}`
  - `maPhongBanGiao: String` `{bắt buộc khi lyDoNhap = HOAN_NHAP_PHONG_BAN}`
  - `trangThai: TrangThaiPhieu` `{MOI_TAO | DA_XAC_NHAN | DA_HUY}`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Kế thừa từ lớp trừu tượng `PhieuKho`.
  - *Tổng hợp (Có các phần)*: Hợp thành mạnh `PhieuNhapKho` *(1)* $\blacklozenge$-- *(1..\*)* `MucNhapKho`.
  - *Các mối liên quan khác*: Liên kết với `Kho`, `NhanVien`, `PhongBan` và sinh các bút toán `TheKho` (`1..1..\*`).

---

### Thẻ CRC-10: `PhieuXuatKho`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `PhieuXuatKho` | **ID**: `CRC-10` \| **Kiểu**: Cụ thể, Lĩnh vực (Kế thừa `PhieuKho`) |
| **Mô tả**: Biểu diễn chứng từ xuất vật tư khỏi kho phục vụ cấp phát phòng ban, điều chuyển kho đi, thanh lý hủy hoặc cân đối kiểm kê | **Ca sử dụng liên quan**: `UC06`, `UC07` |
| **Các trách nhiệm** | **Các đối tác** |
| - Kế thừa dữ liệu từ `YeuCauCapPhat` đã duyệt (`BR22`)<br>- Kiểm tra chống xuất âm (`BR21`) và kiểm tra khóa kiểm kê (`BR23`)<br>- Lập biên bản bàn giao ký nhận 2 bên và xác nhận hoàn tất xuất kho (`BR24`, `BR38`) | - `PhieuKho` (lớp cha)<br>- `Kho` (xuất & nhận)<br>- `NhanVien` (thủ kho)<br>- `PhongBan` (đơn vị nhận)<br>- `YeuCauCapPhat`<br>- `MucXuatKho`<br>- `BienBanBanGiao`<br>- `TheKho` |

**Mặt sau (`PhieuXuatKho`):**
- **Các thuộc tính**:
  - *(Kế thừa từ `PhieuKho`)*: `maPhieu: String` `{PXK-YYYYMMDD-XXX, BR20}`, `ngayLap: LocalDateTime`, `maKho: String`, `maNhanVien: String`, `ghiChu: String`
  - `lyDoXuat: LyDoXuat` `{CAP_PHAT_PHONG_BAN | CHUYEN_KHO_DI | THANH_LY_HUY | CAN_DOI_KIEM_KE}`
  - `yeuCauCanCu: YeuCauCapPhat`, `maYeuCau: String` `{bắt buộc DA_DUYET khi CAP_PHAT_PHONG_BAN}`
  - `maPhongBanNhan: String`, `maKhoNhan: String`
  - `trangThai: TrangThaiPhieu` `{MOI_TAO | DA_XAC_NHAN | DA_HUY}`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Kế thừa từ lớp trừu tượng `PhieuKho`.
  - *Tổng hợp (Có các phần)*: Hợp thành mạnh `PhieuXuatKho` *(1)* $\blacklozenge$-- *(1..\*)* `MucXuatKho`.
  - *Các mối liên quan khác*: Liên kết 1-1 với `BienBanBanGiao`, tham chiếu `YeuCauCapPhat`, `Kho`, `PhongBan`, `NhanVien` và sinh bút toán `TheKho`.

---

### Thẻ CRC-11: `PhienKiemKe`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `PhienKiemKe` | **ID**: `CRC-11` \| **Kiểu**: Cụ thể, Lĩnh vực (Kiểm toán) |
| **Mô tả**: Biểu diễn đợt kiểm kê hiện vật định kỳ hoặc đột xuất tại một kho, chốt số dư sổ sách và cân bằng sai lệch | **Ca sử dụng liên quan**: `UC07` |
| **Các trách nhiệm** | **Các đối tác** |
| - Kiểm tra chỉ cho phép tối đa 1 phiên đang mở trên 1 kho (`BR26`)<br>- Chốt ảnh tồn sổ sách (Stock Snapshot) và tạm khóa giao dịch kho (`BR27`)<br>- Tiếp nhận số liệu đếm thực tế, tính chênh lệch và yêu cầu giải trình (`BR28`)<br>- Phê duyệt đóng phiên, sinh phiếu cân bằng kho (`BR29`) và mở khóa kho | - `Kho`<br>- `NhanVien` (hội đồng kiểm kê)<br>- `MucKiemKe`<br>- `PhieuNhapKho` (cân đối thừa)<br>- `PhieuXuatKho` (cân đối thiếu)<br>- `TonKho` |

**Mặt sau (`PhienKiemKe`):**
- **Các thuộc tính**:
  - `maPhien: String` `{PKK-YYYYMMDD-XXX, duy nhất}`
  - `kho: Kho`, `maKho: String` `{maKho = kho.getMaKho()}`
  - `ngayBatDau: LocalDateTime`, `ngayHoanTat: LocalDateTime` `{ngayHoanTat >= ngayBatDau}`
  - `phamViKiemKe: String`
  - `trangThai: TrangThaiKiemKe` `{DANG_KIEM_DEM | CHO_GIAI_TRINH | DA_PHE_DUYET | HOAN_THANH | DA_HUY}`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Không có.
  - *Tổng hợp (Có các phần)*: Hợp thành mạnh `PhienKiemKe` *(1)* $\blacklozenge$-- *(1..\*)* `MucKiemKe`.
  - *Các mối liên quan khác*: Thực hiện trên `Kho`, chủ trì bởi `NhanVien`, sinh chứng từ điều chỉnh `PhieuNhapKho` / `PhieuXuatKho`.

---

### Thẻ CRC-12: `TheKho`
| Mặt trước | Nội dung |
|:--|:--|
| **Tên lớp**: `TheKho` | **ID**: `CRC-12` \| **Kiểu**: Cụ thể, Lĩnh vực (Sổ cái bất biến) |
| **Mô tả**: Biểu diễn một bút toán biến động tồn kho kế toán nội bộ (Stock Card Ledger — Append-only) phục vụ truy vết X-N-T | **Ca sử dụng liên quan**: `UC05`, `UC06`, `UC07` |
| **Các trách nhiệm** | **Các đối tác** |
| - Ghi nhận bất biến mỗi lần tăng/giảm tồn kho kèm chứng từ căn cứ (`DI-05`, `BR18`)<br>- Bảo toàn công thức cân đối `tonLuyKeSauGD = tonTruocGD + soLuongBienDong`<br>- Cung cấp chuỗi dữ liệu chuẩn lập Báo cáo Xuất – Nhập – Tồn kỳ (`BR41`) | - `Kho`<br>- `VatTu`<br>- `TonKho`<br>- `PhieuNhapKho`<br>- `PhieuXuatKho` |

**Mặt sau (`TheKho`):**
- **Các thuộc tính**:
  - `id: Long` `{tự tăng bất biến, cấm UPDATE/DELETE}`
  - `maKho: String`, `maVT: String`
  - `maPhieuNhap: String`, `maPhieuXuat: String` `{(maPhieuNhap <> null XOR maPhieuXuat <> null)}`
  - `loaiPhatSinh: String` `{NHAP_KHO | XUAT_KHO | DIEU_CHINH_KIEM_KE}`
  - `soLuongBienDong: Integer` `{soLuongBienDong <> 0}`
  - `tonLuyKeSauGD: Integer` `{tonLuyKeSauGD >= 0}`
  - `ngayGhiSo: LocalDateTime`
- **Các mối quan hệ**:
  - *Khái quát hóa (thuộc loại)*: Không có.
  - *Tổng hợp (Có các phần)*: Không có.
  - *Các mối liên quan khác*: Gắn với `Kho`, `VatTu`, `TonKho`, và trỏ loại trừ (XOR) tới `PhieuNhapKho` hoặc `PhieuXuatKho`.

---

## Phần 2 — Báo cáo Kiểm chứng Cân bằng Mô hình Phân tích (Model Balancing Audit — 6 Nhóm / 33 Tiêu chí)

Thực hiện kiểm toán chéo toàn bộ bộ tài liệu phân tích và thiết kế của Nhóm 8 dựa trên **đúng 6 nhóm / 33 tiêu chí kiểm chứng cân bằng mô hình** trong bài giảng **`20222-ChuyenSangThietKe.pdf` (Slides 9–14)**.

### 2.1 Bảng Kiểm chứng Đầy đủ 33 Tiêu chí

#### Nhóm 1: Cân bằng các Mô hình Chức năng (7 tiêu chí — Slide 9)
| STT | Tiêu chí kiểm chứng (Slide 9) | Tài liệu đối chiếu Nhóm 8 | Kết quả | Ghi chú đối soát |
|:---:|:---|:---|:---:|:---|
| **1.1** | Ánh xạ 2 chiều giữa các sự kiện trong đặc tả UC và các hoạt động trong sơ đồ hoạt động | `03-use-case-specs.md` $\leftrightarrow$ `04-activity-diagrams.md` | **Đạt** | Các bước nghiệp vụ của UC03, UC04, UC05, UC06, UC07 khớp các nhánh Activity Diagrams |
| **1.2** | Các nút đối tượng (nếu có) trong sơ đồ hoạt động phải được sử dụng trong đặc tả UC | `04-activity-diagrams.md` $\leftrightarrow$ `03-use-case-specs.md` | **Đạt** | Các đối tượng `YeuCauCapPhat`, `PhieuNhapKho`, `PhieuXuatKho`, `PhienKiemKe` đều được mô tả đầy đủ |
| **1.3** | Thứ tự các sự kiện trong đặc tả UC phải nhất quán với thứ tự hoạt động trong sơ đồ hoạt động | `03-use-case-specs.md` $\leftrightarrow$ `04-activity-diagrams.md` | **Đạt** | Luồng duyệt (UC04) $\rightarrow$ xuất kho & cảnh báo (UC06) $\rightarrow$ cân bằng kiểm kê (UC07) đúng trình tự |
| **1.4** | Đảm bảo tương ứng 1-1 giữa các UC trong sơ đồ UC tổng quan và các đặc tả UC | `02-use-case-diagram.md` $\leftrightarrow$ `03-use-case-specs.md` $\leftrightarrow$ `17-functional-model.md` | **Đạt** | Đúng 07 UC cốt lõi (`UC01`–`UC07`), không có UC dư hoặc thiếu |
| **1.5** | Các tác nhân có trong đặc tả UC phải được biểu diễn trên sơ đồ UC | `03-use-case-specs.md` $\leftrightarrow$ `02-use-case-diagram.md` | **Đạt** | 4 tác nhân người (Admin, Quản lý kho, Thủ kho, Đại diện Phòng ban) + tác nhân SMTP Gateway khớp UCP (`16-ucp-estimation.md`) |
| **1.6** | Các cổ đông / bên liên quan trong đặc tả UC phải được biểu diễn như tác nhân trên sơ đồ UC | `01-system-request.md`, `03-use-case-specs.md` $\leftrightarrow$ `02-use-case-diagram.md` | **Đạt** | Các bên liên quan nội bộ (Ban Giám đốc dùng báo cáo qua Quản lý kho, Phòng ban, Thủ kho, Dịch vụ Email) đều ánh xạ rõ |
| **1.7** | Các mối quan hệ trong đặc tả UC phải nhất quán với mối quan hệ trên sơ đồ UC | `03-use-case-specs.md` $\leftrightarrow$ `02-use-case-diagram.md` $\leftrightarrow$ `17-functional-model.md` | **Đạt** | `UC06 --<<include>>--> UC04` và `UC03 --<<extend>>--> UC04` thống nhất giữa sơ đồ và đặc tả |

#### Nhóm 2: Cân bằng các Mô hình Cấu trúc (8 tiêu chí — Slide 10)
| STT | Tiêu chí kiểm chứng (Slide 10) | Tài liệu đối chiếu Nhóm 8 | Kết quả | Ghi chú đối soát |
|:---:|:---|:---|:---:|:---|
| **2.1** | Tương ứng 1-1 giữa các thẻ CRC và các lớp trên sơ đồ lớp | `19-transition-to-design-and-crc.md` $\leftrightarrow$ `05-domain-class-diagram.md` | **Đạt** | 12 thẻ CRC cốt lõi ánh xạ chính xác sang 12 lớp trung tâm trên Domain Class Diagram |
| **2.2** | Các trách nhiệm liệt kê trong thẻ CRC phải được thể hiện bằng các phương thức trong sơ đồ lớp | Phần 1 (Thẻ CRC) $\leftrightarrow$ `05-domain-class-diagram.md`, `12-design-class-diagram.md` | **Đạt** | Mọi trách nhiệm nghiệp vụ trên CRC (`layTonKhaDung`, `pheDuyet`, `chotSoDuSoSach`...) đều có phương thức tương ứng |
| **2.3** | Các đối tác trong thẻ CRC được thể hiện bằng mối quan hệ liên kết trong sơ đồ lớp | Phần 1 (Thẻ CRC) $\leftrightarrow$ `05-domain-class-diagram.md` | **Đạt** | Toàn bộ đối tác (Collaborators) trên 12 thẻ CRC khớp các đường liên kết trên sơ đồ lớp |
| **2.4** | Các thuộc tính trong thẻ CRC phải gắn kết với thuộc tính lớp trên sơ đồ lớp | Phần 1 (Thẻ CRC) $\leftrightarrow$ `05-domain-class-diagram.md` | **Đạt** | Khớp 100%, bổ sung tường minh bất biến `{...}` và `dinhMucKy`, `cccd`, `soLuongDaGiuCho` |
| **2.5** | Các thuộc tính có kiểu là lớp khác được biểu diễn bằng quan hệ tổng hợp/liên kết giữa các lớp | Phần 1 (Thẻ CRC) $\leftrightarrow$ `05-domain-class-diagram.md` | **Đạt** | Quan hệ hợp thành Header–Line Item (`YeuCauCapPhat *-- ChiTietYeuCau`, `PhieuNhapKho *-- MucNhapKho`, `PhieuXuatKho *-- MucXuatKho`, `PhienKiemKe *-- MucKiemKe`) |
| **2.6** | Các mối quan hệ trong thẻ CRC phải nhất quán với mối quan hệ trên sơ đồ lớp | Phần 1 (Thẻ CRC) $\leftrightarrow$ `05-domain-class-diagram.md` | **Đạt** | Khái quát hóa `PhieuKho` và liên kết giữa các lớp hoàn toàn đồng nhất |
| **2.7** | Chỉ sử dụng lớp liên kết (Association Class) cho liên kết có thuộc tính không nằm ở 2 lớp đầu | `05-domain-class-diagram.md` (`TonKho`) | **Đạt** | `TonKho` (`soLuong`, `soLuongDaGiuCho`, `dangKhoaKiemKe`) là lớp liên kết giữa `Kho` và `VatTu` |
| **2.8** | Các sơ đồ đối tượng phải tương thích với sơ đồ lớp: Thuộc tính, cơ số, liên kết | `06-object-diagrams.md` $\leftrightarrow$ `05-domain-class-diagram.md` | **Đạt** | Các thực thể mẫu `PNK`, `PXK`, `KHO-HN-01`, `VT-DELL-OPT` khớp kiểu thuộc tính và bội số quan hệ |

#### Nhóm 3: Cân bằng các Mô hình Hành vi (5 tiêu chí — Slide 11)
| STT | Tiêu chí kiểm chứng (Slide 11) | Tài liệu đối chiếu Nhóm 8 | Kết quả | Ghi chú đối soát |
|:---:|:---|:---|:---:|:---|
| **3.1** | Cùng tác nhân & đối tượng trong mỗi cặp sơ đồ tuần tự và sơ đồ giao tiếp tương ứng | `business-sequence-diagrams.puml` $\leftrightarrow$ `communication-diagrams.puml` | **Đạt** | Cả 7 cặp `business-seq-uc01..07` và `comm-uc01..07` dùng chung tác nhân & đối tượng miền |
| **3.2** | Cùng thông điệp (tên, tham số, nguồn, đích, điều kiện bảo vệ) trong mỗi cặp tuần tự và giao tiếp | `business-sequence-diagrams.puml` $\leftrightarrow$ `communication-diagrams.puml` | **Đạt** | Các thông điệp nghiệp vụ và guard `[sl <= tonKhaDung]`, `[chenhLech != 0]` nhất quán |
| **3.3** | Cùng thứ tự thông điệp trong cặp sơ đồ tuần tự (trục thời gian) và giao tiếp (số thứ tự) | `business-sequence-diagrams.puml` $\leftrightarrow$ `communication-diagrams.puml` | **Đạt** | Đánh số thứ tự tuần tự 1, 2, 3... khớp trục thời gian trên-xuống |
| **3.4** | Các bước chuyển trạng thái trong sơ đồ máy trạng thái phải gắn kết với thông điệp trong sơ đồ tương tác | `09-state-machine.md` $\leftrightarrow$ `sequence-diagrams.puml`, `real-sequence-diagrams.puml` | **Đạt** | Chuyển trạng thái `CHO_DUYET -> DA_DUYET/TU_CHOI -> HOAN_THANH` gắn thông điệp `pheDuyetYeuCau()`, `tuChoiYeuCau()`, `taoPhieuXuatKho()` |
| **3.5** | Các giá trị trong ma trận CRUD(E) phải gắn kết với thông điệp trong các sơ đồ tương tác | `17-functional-model.md` (Mục 5) $\leftrightarrow$ `sequence-diagrams.puml`, `real-sequence-diagrams.puml` | **Đã khắc phục** | Bổ sung đủ `real-seq-uc01..uc04` và đồng bộ đầy đủ **23 bảng 3NF + 02 SQL Views** (`quyen`, `vai_tro_quyen`, `nhat_ky_kiem_toan`, `lich_su_phe_duyet`, `the_kho`, cùng `v_canh_bao_ton_kho`, `v_bao_cao_xnt`) khớp toàn bộ CRUD(E) |

#### Nhóm 4: Cân bằng các Mô hình Chức năng $\leftrightarrow$ Cấu trúc (4 tiêu chí — Slide 12)
| STT | Tiêu chí kiểm chứng (Slide 12) | Tài liệu đối chiếu Nhóm 8 | Kết quả | Ghi chú đối soát |
|:---:|:---|:---|:---:|:---|
| **4.1** | Mỗi lớp trên sơ đồ lớp phải được gắn với ít nhất 1 ca sử dụng | `05-domain-class-diagram.md` $\leftrightarrow$ `17-functional-model.md` | **Đạt** | Không có lớp cô lập; mọi lớp đều phục vụ ít nhất 1 trong 7 UC |
| **4.2** | Mỗi hoạt động trong sơ đồ hoạt động và mỗi sự kiện trong đặc tả UC phải gắn với ít nhất 1 phương thức trên sơ đồ lớp | `03-use-case-specs.md`, `04-activity-diagrams.md` $\leftrightarrow$ `05-domain-class-diagram.md`, `12-design-class-diagram.md` | **Đã khắc phục** | DCD cũ thiếu Service cho UC01..UC04, UC07; đã bổ sung `AuthService`, `VatTuService`, `YeuCauCapPhatService`, `KiemKeService` |
| **4.3** | Mỗi nút đối tượng trên sơ đồ hoạt động phải là thuộc tính hoặc đối tượng thuộc lớp trong sơ đồ lớp | `04-activity-diagrams.md` $\leftrightarrow$ `05-domain-class-diagram.md` | **Đạt** | Khớp 100% |
| **4.4** | Mỗi thuộc tính hoặc mối quan hệ trên sơ đồ lớp phải gắn với ít nhất 1 chủ thể/đối tượng của sự kiện trong đặc tả UC | `05-domain-class-diagram.md` $\leftrightarrow$ `03-use-case-specs.md`, `17-functional-model.md` | **Đạt** | Các thuộc tính như `cccd`, `dinhMucKy`, `nguongTonKho`, `soLuongDaGiuCho` đều có BR/sự kiện tương ứng |

#### Nhóm 5: Cân bằng các Mô hình Chức năng $\leftrightarrow$ Hành vi (4 tiêu chí — Slide 13)
| STT | Tiêu chí kiểm chứng (Slide 13) | Tài liệu đối chiếu Nhóm 8 | Kết quả | Ghi chú đối soát |
|:---:|:---|:---|:---:|:---|
| **5.1** | Các sơ đồ tương tác phải được gắn với ca sử dụng | `ssd.puml`, `sequence-diagrams.puml`, `real-sequence-diagrams.puml` $\leftrightarrow$ `03-use-case-specs.md` | **Đã khắc phục** | Đã bổ sung 4 sơ đồ tuần tự thiết kế cho UC01..UC04 để phủ kín 7/7 UC ở mức thiết kế |
| **5.2** | Các tác nhân trong sơ đồ tương tác hoặc ma trận CRUD(E) phải gắn với tác nhân trong ca sử dụng | `ssd.puml`, `17-functional-model.md` $\leftrightarrow$ `02-use-case-diagram.md` | **Đạt** | Khớp 4 tác nhân chính + EmailService |
| **5.3** | Các thông điệp trong sơ đồ tương tác, bước chuyển máy trạng thái và giá trị ma trận CRUD(E) phải gắn với hoạt động/sự kiện UC | `04`, `07`, `08`, `09`, `17`, `20` | **Đã khắc phục** | Chuẩn hóa tên phương thức & mã UC trong `20-real-use-cases.md` và ghi nhận lỗi đánh số `UC06/07` trong `15-ui-design.md` |
| **5.4** | Tất cả các đối tượng phức tạp trong sơ đồ hoạt động phải được biểu diễn bằng sơ đồ máy trạng thái | `04-activity-diagrams.md` $\leftrightarrow$ `09-state-machine.md` | **Đạt** | `YeuCauCapPhat`, `PhieuXuatKho`, `VatTu` đều có State Machine Diagrams chi tiết |

#### Nhóm 6: Cân bằng các Mô hình Cấu trúc $\leftrightarrow$ Hành vi (5 tiêu chí — Slide 14)
| STT | Tiêu chí kiểm chứng (Slide 14) | Tài liệu đối chiếu Nhóm 8 | Kết quả | Ghi chú đối soát |
|:---:|:---|:---|:---:|:---|
| **6.1** | Sơ đồ máy trạng thái phải gắn với đối tượng thuộc lớp có trong sơ đồ lớp | `09-state-machine.md` $\leftrightarrow$ `05-domain-class-diagram.md` | **Đạt** | `YeuCauCapPhat`, `PhieuXuatKho`, `VatTu` đều là lớp cốt lõi |
| **6.2** | Các đối tượng trong sơ đồ tương tác phải thuộc lớp có trong sơ đồ lớp | `real-sequence-diagrams.puml`, `sequence-diagrams.puml` $\leftrightarrow$ `design-class-diagram.puml` | **Đã khắc phục** | Sau khi bổ sung đầy đủ các lớp Controller/Service/DAM trong DCD, 100% đối tượng trên sơ đồ tuần tự đều có mặt trên DCD |
| **6.3** | Các thông điệp trong sơ đồ tương tác và bước chuyển trạng thái phải gắn với phương thức trong lớp | `real-sequence-diagrams.puml`, `09-state-machine.md` $\leftrightarrow$ `design-class-diagram.puml` | **Đạt** | Đồng bộ 1-1 với 14 Hợp đồng thông điệp (`HD-01`..`HD-14`) |
| **6.4** | Các trạng thái của đối tượng trong máy trạng thái phải biểu diễn bằng thành phần trong sơ đồ lớp | `09-state-machine.md` $\leftrightarrow$ `05-domain-class-diagram.md` | **Đạt** | Các `<<enumeration>>` `TrangThaiYeuCau`, `TrangThaiPhieu`, `TrangThaiVT`, `TrangThaiKiemKe`, `TrangThaiTaiKhoan` đều định nghĩa rõ |
| **6.5** | Các đối tượng trong ma trận CRUD(E) phải thuộc lớp có trong sơ đồ lớp | `17-functional-model.md` $\leftrightarrow$ `05-domain-class-diagram.md`, `13-database-design.md` | **Đã khắc phục** | Chuẩn hóa 27 thực thể miền và ánh xạ thành **23 bảng 3NF + 02 SQL Views** (`v_canh_bao_ton_kho`, `v_bao_cao_xnt`) + 10 Indexes |

---

### 2.2 Tổng hợp các Bất nhất Đã Phát hiện & Phương án Khắc phục

| Mã Lỗi | Hạng mục phát hiện bất nhất | Chi tiết lỗi trên tài liệu Nhóm 8 | Trạng thái & Hành động khắc phục |
|:---:|:---|:---|:---|
| **AUDIT-01** | **Số bảng CSDL (`18` $\rightarrow$ `23` bảng 3NF + `02` SQL Views)** | `13-database-design.md`, `schema.sql`, `database-design.puml` cũ chỉ có 18 bảng và chưa đồng bộ cú pháp PostgreSQL 16 (Port `5432`), thiếu các thực thể `Quyen`, `LichSuPheDuyet`, `NhatKyKiemToan`, `TheKho`. | **Đã khắc phục triệt để**: Nâng cấp `database/schema.sql`, `database/seed-data.sql`, `database-design.puml`, `13-database-design.md` lên **23 bảng 3NF + 02 SQL Views (`v_canh_bao_ton_kho`, `v_bao_cao_xnt`) + 10 Indexes** chuẩn **PostgreSQL 16**, dùng thống nhất `VatTu`/`vat_tu`/`ma_vt`, bổ sung đầy đủ FK, CHECK, `GENERATED ALWAYS AS STORED` và dữ liệu mẫu. |
| **AUDIT-02** | **Vi phạm phân tầng trong DCD (`Controller -> DAO`)** | Tại `design-class-diagram.puml` dòng 235 cũ: `YeuCauCapPhatController --> YeuCauCapPhatDAO` (nhảy cóc qua tầng Service, vi phạm kiến trúc 5 tầng `HCI` – `PD` – `DM` – `PA` – `Foundation` ở `10-package-diagram.md`). Đồng thời `KiemKeController` chưa nối `KiemKeService`, thiếu cặp Interface/Impl cho `YeuCauCapPhatService`, `KiemKeService`, `VatTuService`, `AuthService`. | **Đã khắc phục triệt để**: Sửa thành `YeuCauCapPhatController --> YeuCauCapPhatService`, `KiemKeController --> KiemKeService`, bổ sung đủ Controller/Service/DAO cho **07/07 UC** và sắp xếp bố cục dọc chống cắt lề phải. |
| **AUDIT-03** | **Sai mã đánh số UC trong tài liệu UI (`15-ui-design.md`)** | Trong `15-ui-design.md` cũ dòng 67 gán nhầm mã `UC06` cho Nhập kho và dòng 94 gán nhầm mã `UC07` cho Xuất kho, bị lệch +1 so với danh mục chuẩn (`UC05`: Nhập kho, `UC06`: Xuất kho, `UC07`: Kiểm kê) ở `02`, `03`, `17`. | **Đã khắc phục triệt để**: Đã chuẩn hóa lại toàn bộ `15-ui-design.md` (đúng `UC05` Nhập kho, `UC06` Xuất kho, `UC07` Kiểm kê, bổ sung wireframe cho cả 07 UC + PDA) và đồng bộ 1-1 với `20-real-use-cases.md` và `prototype/index.html`. |
| **AUDIT-04** | **Định danh Hồ Hà An Nam (TV7)** | Các tài liệu phân tích và quản lý trước đây còn để chỗ trống tên cho chủ trì `UC07`. | **Đã khắc phục triệt để**: Đã chuẩn hóa tên chủ trì `UC07` là **Hồ Hà An Nam (TV7)** xuyên suốt hồ sơ thiết kế (`19`, `20`, `21`, `22`) cũng như trong `README.md`, `PHAN-CONG-NHIEM-VU.md` và `03-use-case-specs.md`. |
| **AUDIT-05** | **Độ phủ Sơ đồ Tuần tự Thiết kế (`UC01`–`UC04`)** | `08-sequence-diagrams.md` mới có 3 sơ đồ thiết kế cho `UC05`, `UC06`, `UC07`; thiếu 4 sơ đồ thiết kế cho `UC01`–`UC04`. | **Đã khắc phục triệt để**: Xây dựng `plantuml/real-sequence-diagrams.puml` (4 sơ đồ theo chuẩn Slide 39) và `20-real-use-cases.md` bao phủ 7/7 UC. |
| **AUDIT-06** | **Bất nhất mã enum `seed-data.sql` vs `05-domain-class-diagram.md`** | `seed-data.sql` cũ dùng `'TIEP_NHAN_PHAN_BO'` và `'CAP_PHAT_NOI_BO'`, khác với enum `'PHAN_BO_CAP_TREN'` và `'CAP_PHAT_PHONG_BAN'` trong `03-use-case-specs.md` & `05-domain-class-diagram.md`. | **Đã khắc phục**: Chuẩn hóa toàn bộ enum trong `schema.sql` (`CHECK` constraints) và `seed-data.sql` khớp 100% với mô hình miền. |

---

## Phần 3 — Lựa chọn Chiến lược Thiết kế & Ma trận Quyết định

Theo quy trình trong **`20222-ChuyenSangThietKe.pdf` (Slides 16–23)**, nhóm phân tích đánh giá **04 chiến lược thiết kế thực hiện** trước khi chốt phương án kiến trúc tối ưu cho **Hệ thống Quản lý Kho hàng và Vật tư Nội bộ Tổ chức ABC**.

### 3.1 Đánh giá 4 Chiến lược theo Bảng 5 Tiêu chí Chuẩn (Slide 22)

| Tiêu chí so sánh (Slide 22) | 1. Phát triển riêng (Custom Development) | 2. Mua gói ứng dụng (Packaged Software) | 3. Tích hợp hệ thống (System Integration) | 4. Gia công phần mềm (Outsourcing) |
|:---|:---|:---|:---|:---|
| **Nhu cầu nghiệp vụ** | **Duy nhất / Đặc thù nội bộ**: Quy trình cấp phát theo định mức phòng ban (`BR35`), khóa kiểm kê theo kho (`BR27`), tuyệt đối **không có phân hệ bán hàng/giá vốn/hóa đơn thương mại** như các ERP/WMS đại trà. | **Phổ biến**: Các gói WMS thương mại (SAP, Odoo, MISA AMIS...) mặc định gắn chặt với mua hàng PO, bán hàng SO, công nợ VAT, gây dư thừa và xung đột quy trình nội bộ. | Kết hợp hệ thống lõi sẵn có với mô-đun tích hợp mới qua API/Wrapper (phù hợp khi tổ chức đã có phần mềm kế toán/nhân sự cũ cần nối tiếp). | Áp dụng cho các tính năng **không phải cốt lõi**; trong khi quy trình cấp phát, kiểm kê và phân quyền nội bộ là nghiệp vụ lõi mang tính bảo mật của tổ chức. |
| **Chuyên môn hiện có** | Nhóm phát triển (07 thành viên CNTT HUST) **nắm vững cả nghiệp vụ kho nội bộ lẫn kỹ thuật** Java 17, Spring Boot 3, PostgreSQL, HTML/JS. | Không đòi hỏi kỹ thuật lập trình lõi, nhưng tốn công cấu hình lại hoặc buộc tổ chức thay đổi quy trình làm việc theo phần mềm. | Đòi hỏi năng lực chuyển đổi dữ liệu (ETL) và viết API cầu nối giữa nhiều nền tảng cũ – mới. | Tổ chức không cần đội ngũ kỹ thuật tự code, nhưng vẫn phải có đầu mối phân tích và nghiệm thu chặt chẽ. |
| **Kỹ năng dự án** | Đội ngũ có định hướng phát triển năng lực thiết kế kiến trúc phân tầng, giao dịch ACID, RBAC và thiết kế hướng đối tượng. | Việc phát triển kỹ năng nội bộ không nằm trong mục tiêu của chiến lược mua gói sẵn. | Nâng cao kỹ năng tích hợp giao thức chuẩn (REST, SMTP, thiết bị phần cứng PDA). | Quyết định gia công là quyết định chiến lược dài hạn, không tích lũy năng lực công nghệ nội tại. |
| **Người quản lý dự án** | Có trưởng nhóm & thành viên kiểm soát chặt phương pháp EUP/OOSAD (từ System Request, UCP, OCL đến Design Sequence). | Đóng vai trò điều phối cấu hình và SLA với nhà cung cấp gói phần mềm. | Điều phối kỹ thuật liên hệ thống, quản lý hợp đồng tích hợp và đồng bộ định dạng dữ liệu. | Yêu cầu trình độ cao quản trị hợp đồng, theo dõi tiến độ trong môi trường của đối tác bên ngoài. |
| **Khung thời gian** | **Linh động** — Phù hợp chu kỳ dự án 15 tuần (1,655 giờ công theo ước lượng UCP) hoặc lộ trình 6 tháng triển khai thực tế tại tổ chức ABC. | Ngắn nếu triển khai nguyên trạng; kéo dài và đội chi phí nếu phải tùy biến loại bỏ phân hệ thương mại. | Trung bình — phụ thuộc độ ổn định của các hệ thống bên ngoài (SMTP, thiết bị PDA). | Ngắn hoặc linh động, nhưng rủi ro trễ do độ trễ trao đổi thông tin 2 chiều và phụ thuộc RFP/RFI. |

---

### 3.2 Ma trận Quyết định Trọng số theo 3 Trục Khả thi (Slide 23)

Dựa trên hướng dẫn tại **Slide 23 (`20222-ChuyenSangThietKe.pdf`)**, các chiến lược được chấm điểm theo thang **1 – 10** trên **3 nhóm tiêu chí Khả thi**:
- **Khả thi Kỹ thuật (Technical Feasibility — Trọng số 35%)**: Phù hợp kiến trúc 3 tầng, xử lý đồng thời ACID trên PostgreSQL 16, linh hoạt tích hợp PDA & SMTP, bảo mật RBAC/BCrypt/JWT.
- **Khả thi Kinh tế (Economic Feasibility — Trọng số 30%)**: Chi phí bản quyền (TCO), chi phí tùy biến/bảo trì dài hạn, phù hợp ngân sách tổ chức nội bộ và quy mô dự án.
- **Khả thi Tổ chức (Organizational Feasibility — Trọng số 35%)**: Mức độ khớp 100% quy trình cấp phát không thương mại, khả năng chấp nhận của thủ kho/cán bộ phòng ban, kiểm soát bí mật dữ liệu nội bộ.

| Tiêu chí đánh giá khả thi (Slide 23) | Trọng số | 1. Phát triển riêng *(Kết hợp Tích hợp SMTP & PDA)* | 2. Mua gói ứng dụng *(COTS WMS)* | 3. Tích hợp hệ thống thuần túy | 4. Gia công phần mềm *(Outsourcing)* |
|:---|:---:|:---:|:---:|:---:|:---:|
| **A. Khả thi Kỹ thuật (35%)** | | | | | |
| - Đáp ứng nghiệp vụ đặc thù không thương mại & ACID/Locking | 20% | **9.5** *(1.90)* | 5.0 *(1.00)* | 7.0 *(1.40)* | 8.0 *(1.60)* |
| - Tích hợp chuẩn mở (SMTP TLS 587, PDA Barcode, REST/PostgreSQL) | 15% | **9.0** *(1.35)* | 6.5 *(0.98)* | 8.5 *(1.28)* | 7.5 *(1.13)* |
| **B. Khả thi Kinh tế (30%)** | | | | | |
| - Tối ưu chi phí bản quyền & tùy biến (Open-source Stack: Java/PG) | 15% | **9.0** *(1.35)* | 4.5 *(0.68)* | 6.5 *(0.98)* | 5.0 *(0.75)* |
| - Chi phí bảo trì, nâng cấp dài hạn không phụ thuộc nhà cung cấp | 15% | **8.5** *(1.28)* | 5.5 *(0.83)* | 6.0 *(0.90)* | 5.5 *(0.83)* |
| **C. Khả thi Tổ chức (35%)** | | | | | |
| - Giữ nguyên quy trình nội bộ, không ép đổi quy trình theo phần mềm ngoài | 20% | **9.5** *(1.90)* | 4.0 *(0.80)* | 7.0 *(1.40)* | 7.5 *(1.50)* |
| - An toàn bảo mật dữ liệu nhân sự/tài sản cơ quan & năng lực làm chủ mã nguồn | 15% | **9.5** *(1.43)* | 7.0 *(1.05)* | 7.5 *(1.13)* | 5.0 *(0.75)* |
| **TỔNG ĐIỂM TRỌNG SỐ (Thang 10)** | **100%** | **9.21 / 10** *(Hạng 1)* | **5.34 / 10** *(Hạng 4)* | **7.09 / 10** *(Hạng 2)* | **6.56 / 10** *(Hạng 3)* |

### 3.3 Kết luận Chiến lược Thiết kế Chọn lựa
Nhóm 8 thống nhất lựa chọn chiến lược **Phát triển riêng (Custom Software Development — `9.21/10`) kết hợp Tích hợp chuẩn dịch vụ phụ trợ (SMTP Email & PDA Barcode Scanner)**:
1. **Xây dựng phần mềm lõi hoàn toàn trong phạm vi nội bộ** bằng **Java 17 + Spring Boot 3 (REST API) + PostgreSQL 16 + Single Page App (HTML5/CSS3/JS)** theo kiến trúc triển khai 3 tầng vật lý (`11-deployment-diagram.md`) và kiến trúc gói phần mềm **5 tầng (`HCI` – `PD` – `DM` – `PA` – `Foundation`)** tại `10-package-diagram.md` *(các đường sống Sơ đồ Tuần tự theo dõi 4 tầng thực thi runtime xuyên qua 5 tầng gói này)*.
2. **Tích hợp mở có kiểm soát**: Kết nối máy chủ thư điện tử tổ chức qua **SMTP over TLS (Port 587)** phục vụ gửi email tự động (`UC01`, `UC03`, `UC04`, `UC06`) và hỗ trợ giao diện web đáp ứng tương thích thiết bị cầm tay **PDA quét mã vạch** tại hiện trường kho (`UC05`, `UC06`, `UC07`).
3. Chiến lược này đảm bảo **100% tính thuần khiết nghiệp vụ nội bộ** (không dính tạp chất thương mại), tối ưu chi phí triển khai bằng công nghệ mã nguồn mở, làm chủ hoàn toàn bảo mật RBAC/Audit Log và khớp đúng năng lực thực thi của 7 thành viên nhóm.
