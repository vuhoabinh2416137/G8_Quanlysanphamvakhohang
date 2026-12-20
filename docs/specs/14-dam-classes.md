# 14 - Thiết kế Các Lớp Truy cập Dữ liệu (Data Access Management - DAM / DAO)

## Cơ sở Thiết kế, Kiến trúc 5 Tầng và Mẫu kiến trúc

Theo giáo trình **IT3120 - Thiết kế Lưu trữ Cố định (`20222-ThietKeLuuTruCoDinh.pdf`)** và mã nguồn mẫu của bộ môn (`demo/dam` và `demo/dao`):
- Trong **kiến trúc phân tầng 5 tầng (`HCI` – `PD` – `DM` – `PA` – `Foundation`)** của [10-package-diagram.md](./10-package-diagram.md), toàn bộ các lớp DAM/DAO thuộc về **Tầng Quản lý Dữ liệu (`DM — Data Management Layer`, gói `com.warehouse.dam`)**, phối hợp với `com.warehouse.db` (`HikariConnectionPool`, `AcidTransactionManager`) để lưu trữ cố định trên PostgreSQL 16 (**23 bảng chuẩn hóa 3NF + 02 SQL Views + 10 Indexes**).
- Theo quy tắc phân tầng nghiêm ngặt (`«access»`), chỉ các lớp dịch vụ ở tầng **Miền Nghiệp vụ (`PD` — `com.warehouse.service`)** mới được phép gọi xuống tầng `DM`; tầng `HCI` (`Controllers`) tuyệt đối không truy cập trực tiếp `DAM/DAO`. *(Lưu ý: trên các Sơ đồ Tuần tự, đường sống hiển thị 4 tầng thực thi runtime xuyên qua 5 tầng gói này: `View/Controller [HCI]` $\rightarrow$ `Service/Entity [PD]` $\rightarrow$ `DAM/DAO [DM]` $\rightarrow$ `Database/SMTP [PA]`.)*
- **Lớp DAM (Data Access Management)**:
  - Đóng gói toàn bộ câu lệnh SQL và logic tương tác JDBC (Java Database Connectivity) với hệ CSDL PostgreSQL 16 bên dưới.
  - Ngăn ngừa việc mã nguồn nghiệp vụ (`Service` / `Domain`) bị phụ thuộc vào câu lệnh SQL hoặc cú pháp riêng của từng hệ quản trị CSDL.
  - Sử dụng cơ chế truyền `DataSource` vào hàm khởi tạo (Constructor Injection) nhằm tối ưu hóa việc tái sử dụng kết nối (Connection Pooling).
  - Sử dụng Java 8+ `Stream<T>` và `Spliterator` để đọc dữ liệu dạng luồng mượt mà, tự động đóng kết nối thông qua phương thức `onClose()` và `mutedClose()`.

---

## Bảng Ánh xạ Tương đương DAM ↔ DAO và Phủ Đầy đủ 23 Bảng + 02 Views PostgreSQL 16

Trong bộ tài liệu thiết kế Nhóm 8, mẫu **`*DAM`** (theo chuẩn giáo trình `ThietKeLuuTruCoDinh` ở `10-package-diagram.md`, `14-dam-classes.md`, `real-sequence-diagrams.puml`) và giao diện **`*DAO`** (theo chuẩn Java/Spring Interface Segregation ở `design-class-diagram.puml`, `sequence-diagrams.puml`, `21-message-contracts-and-methods.md`) là **hai cách đặt tên tương đương ở tầng `DM`** (mỗi lớp `XxxDAM` là hiện thực JDBC/PostgreSQL của giao diện `XxxDAO` tương ứng):

| Lớp DAM (`10`, `14`, `real-seq`) | Giao diện DAO Tương đương (`12`, `seq`, `21`) | Bảng / View PostgreSQL 16 Ánh xạ (23 bảng 3NF + 02 Views) | UC liên quan | Vai trò chính |
|:--|:--|:--|:--:|:--|
| **`AbstractDAM<T, ID>`** | **`GenericDAO<T, ID>`** | *(Lớp/Giao diện cơ sở trừu tượng)* | `UC01`–`UC07` | Hợp đồng CRUD chuẩn (`getAll`/`findAll`, `getById`/`findById`, `add`/`save`, `update`, `delete`) |
| **`TaiKhoanDAM`** / `AuthDAM` | **`AuthDAO`** | `tai_khoan`, `nhan_vien`, `vai_tro`, `tai_khoan_vai_tro`, `quyen`, `vai_tro_quyen` | `UC01` | Quản lý hồ sơ nhân sự, tài khoản BCrypt (`so_lan_sai`, `bat_buoc_doi_mk`) và ma trận phân quyền RBAC |
| **`NhatKyKiemToanDAM`** *(Bổ sung)* | `AuthDAO` *(nhánh `saveAuditLog`)* / `AuditLogDAO` | `nhat_ky_kiem_toan` | `UC01`–`UC07` | Ghi & truy vấn nhật ký kiểm toán an toàn bất biến (Append-only Audit Log, `ma_log`, `dia_chi_ip`) |
| **`VatTuDAM`** | **`VatTuDAO`** | `vat_tu` | `UC02` | Lưu trữ, tìm kiếm, soft-delete vật tư (`ma_vt`, `ten_vt`, `trang_thai`) |
| **`DanhMucDAM`** *(Bổ sung)* | `VatTuDAO` *(nhánh `findAllCategories`)* / `DanhMucDAO` | `danh_muc` | `UC02` | Quản trị cây danh mục đệ quy cha–con, kiểm tra chống chu trình (`BR11`) |
| **`PhongBanDAM`** | `PhongBanDAO` | `phong_ban` | `UC01`, `UC03` | Quản lý đơn vị nội bộ và hạn mức kỳ (`han_muc_ky`) |
| **`YeuCauCapPhatDAM`** | **`YeuCauCapPhatDAO`** | `yeu_cau_cap_phat`, `chi_tiet_yeu_cau` | `UC03`, `UC04`, `UC06` | Quản lý phiếu yêu cầu cấp phát và các dòng chi tiết vật tư đề nghị/duyệt |
| **`LichSuPheDuyetDAM`** *(Bổ sung)* | `LichSuPheDuyetDAO` | `lich_su_phe_duyet` | `UC04`, `UC07` | Lưu vết quyết định duyệt toàn phần/một phần/từ chối và người duyệt |
| **`KhoDAM`** | `KhoDAO` | `kho`, `vi_tri_kho` | `UC02`, `UC05`–`UC07` | Quản lý danh mục kho nội bộ và tọa độ kệ 4 cấp (`day_ke, ke, tang, o_ke`) |
| **`TonKhoDAM`** | **`TonKhoDAO`** | `ton_kho` + View `v_canh_bao_ton_kho` | `UC02`, `UC04`–`UC07` | Khóa dòng `FOR UPDATE`, cộng/trừ `so_luong_thuc_te`, giữ chỗ, định mức `nguong_toi_thieu`/`nguong_toi_da` và khóa kiểm kê |
| **`PhieuNhapKhoDAM`** | **`PhieuNhapDAO`** | `phieu_nhap_kho`, `muc_nhap_kho` | `UC05`, `UC07` | Lưu chứng từ nhập kho, điều chuyển đến và phiếu nhập cân đối kiểm kê |
| **`PhieuXuatKhoDAM`** | **`PhieuXuatDAO`** | `phieu_xuat_kho`, `muc_xuat_kho` | `UC06`, `UC07` | Lưu chứng từ xuất kho, chi tiết thực xuất và thông tin bàn giao ký 2 bên (`ma_bbbg`, `thoi_gian_ky_nhan`, `xac_nhan_hai_ben`) |
| **`TheKhoDAM`** *(Bổ sung)* | **`TheKhoDAO`** | `the_kho` + View `v_bao_cao_xnt` | `UC05`–`UC07` | Ghi sổ cái biến động tồn kho bất biến (Stock Card) và truy xuất báo cáo XNT |
| **`PhienKiemKeDAM`** | **`KiemKeDAO`** | `phien_kiem_ke`, `muc_kiem_ke` | `UC07` | Quản lý phiên kiểm kê (gộp `truong_ban_kk`, `thanh_vien_ban_kk`), chốt sổ sách và lưu giải trình sai lệch (`chenh_lech` tự tính `GENERATED ALWAYS AS ... STORED`) |

### Đặc tả Các Lớp DAM Bổ sung (Đồng bộ với `10-package-diagram.md` & CSDL 23 Bảng + 02 Views)
1. **`DanhMucDAM extends AbstractDAM<DanhMuc, String>`** *(Ánh xạ bảng `danh_muc`)*:
   - Phương thức chuyên biệt: `findAllCategories(): List<DanhMuc>`, `existsSiblingName(tenDM, maCha, maDM): Boolean`, `hasChildOrItems(maDM): Boolean`.
   - Đảm bảo kiểm tra `BR10`, `BR11` (ngăn vòng lặp cây danh mục) và `BR12` (không xóa danh mục đang chứa con hoặc vật tư).
2. **`TheKhoDAM extends AbstractDAM<TheKho, Long>`** *(Ánh xạ bảng `the_kho` & View `v_bao_cao_xnt`)*:
   - Phương thức chuyên biệt: `appendLedger(entry: TheKho): void`, `findHistoryByKhoAndVatTu(maKho, maVT, from, to): Stream<TheKho>`, `aggregateXNT(maKho, from, to): List<BaoCaoXNTItem>`.
   - Chỉ hỗ trợ thao tác chèn mới (`INSERT` — Append-only) theo bất biến **`DI-05`**, tuyệt đối không cài đặt `UPDATE`/`DELETE` vật lý lên sổ thẻ kho.
3. **`NhatKyKiemToanDAM extends AbstractDAM<NhatKyKiemToan, Long>`** *(Ánh xạ bảng `nhat_ky_kiem_toan`)*:
   - Phương thức chuyên biệt: `saveAuditLog(log: NhatKyKiemToan): void`, `findByActorAndRange(tenDangNhap, from, to): Stream<NhatKyKiemToan>`.
   - Phục vụ `BR08` và `AuditLogObserver` cho toàn bộ thao tác phân quyền (`UC01`) và biến động kho nhạy cảm.
4. **`LichSuPheDuyetDAM extends AbstractDAM<LichSuPheDuyet, Long>`** *(Ánh xạ bảng `lich_su_phe_duyet`)*:
   - Phương thức chuyên biệt: `recordDecision(history: LichSuPheDuyet): Boolean`, `findByYeuCau(maYeuCau): List<LichSuPheDuyet>`.
   - Lưu vết bất biến mọi quyết định thẩm định (`DUYET_TOAN_PHAN`, `DUYET_MOT_PHAN`, `TU_CHOI`) và truy vấn cảnh báo tồn thấp qua View `v_canh_bao_ton_kho` khi `ton_kho.so_luong_thuc_te <= ton_kho.nguong_toi_thieu` (`BR06`).

---

## Cấu trúc Lớp DAM Cơ sở (`AbstractDAM<T, ID>`)

```java
public abstract class AbstractDAM<T, ID> {
    protected final DataSource dataSource;

    public AbstractDAM(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    protected Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    protected void mutedClose(Connection c, Statement s, ResultSet r) {
        try { if (r != null) r.close(); } catch (SQLException ignored) {}
        try { if (s != null) s.close(); } catch (SQLException ignored) {}
        try { if (c != null) c.close(); } catch (SQLException ignored) {}
    }

    public abstract Stream<T> getAll() throws Exception;
    public abstract Optional<T> getById(ID id) throws Exception;
    public abstract boolean add(T entity) throws Exception;
    public abstract boolean update(T entity) throws Exception;
    public abstract boolean delete(T entity) throws Exception;
    protected abstract T createEntity(ResultSet rs) throws SQLException;
}
```

---

## Minh họa Cài đặt Thực tế: `VatTuDAM`

Lớp `VatTuDAM` quản lý lưu trữ cho thực thể `VatTu` (bảng `vat_tu`):

```java
public class VatTuDAM extends AbstractDAM<VatTu, String> {

    public VatTuDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public Stream<VatTu> getAll() throws Exception {
        Connection conn = getConnection();
        PreparedStatement stmt = conn.prepareStatement("SELECT * FROM vat_tu");
        ResultSet rs = stmt.executeQuery();
        return StreamSupport.stream(new Spliterators.AbstractSpliterator<VatTu>(Long.MAX_VALUE, Spliterator.ORDERED) {
            @Override
            public boolean tryAdvance(Consumer<? super VatTu> action) {
                try {
                    if (!rs.next()) return false;
                    action.accept(createEntity(rs));
                    return true;
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
        }, false).onClose(() -> mutedClose(conn, stmt, rs));
    }

    @Override
    public Optional<VatTu> getById(String maVT) throws Exception {
        String sql = "SELECT * FROM vat_tu WHERE ma_vt = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, maVT);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(createEntity(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean add(VatTu vt) throws Exception {
        String sql = "INSERT INTO vat_tu (ma_vt, ten_vt, don_vi_tinh, quy_cach, hinh_anh_url, trang_thai, ma_danh_muc) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, vt.getMaVT());
            stmt.setString(2, vt.getTenVT());
            stmt.setString(3, vt.getDonViTinh());
            stmt.setString(4, vt.getQuyCach());
            stmt.setString(5, vt.getHinhAnhURL());
            stmt.setString(6, vt.getTrangThai().name());
            stmt.setString(7, vt.getMaDanhMuc());
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public boolean update(VatTu vt) throws Exception {
        String sql = "UPDATE vat_tu SET ten_vt = ?, don_vi_tinh = ?, quy_cach = ?, " +
                     "hinh_anh_url = ?, trang_thai = ?, ma_danh_muc = ? WHERE ma_vt = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, vt.getTenVT());
            stmt.setString(2, vt.getDonViTinh());
            stmt.setString(3, vt.getQuyCach());
            stmt.setString(4, vt.getHinhAnhURL());
            stmt.setString(5, vt.getTrangThai().name());
            stmt.setString(6, vt.getMaDanhMuc());
            stmt.setString(7, vt.getMaVT());
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public boolean delete(VatTu vt) throws Exception {
        // Soft delete: chuyển sang trạng thái NGUNG_SU_DUNG để bảo toàn toàn vẹn lịch sử giao dịch kho
        String sql = "UPDATE vat_tu SET trang_thai = 'NGUNG_SU_DUNG' WHERE ma_vt = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, vt.getMaVT());
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    protected VatTu createEntity(ResultSet rs) throws SQLException {
        VatTu vt = new VatTu();
        vt.setMaVT(rs.getString("ma_vt"));
        vt.setTenVT(rs.getString("ten_vt"));
        vt.setDonViTinh(rs.getString("don_vi_tinh"));
        vt.setQuyCach(rs.getString("quy_cach"));
        vt.setHinhAnhURL(rs.getString("hinh_anh_url"));
        vt.setTrangThai(TrangThaiVT.valueOf(rs.getString("trang_thai")));
        vt.setMaDanhMuc(rs.getString("ma_danh_muc"));
        return vt;
    }
}
```

---

## Cài đặt Lớp `YeuCauCapPhatDAM`

Lớp quản lý các giao dịch đề nghị cấp phát vật tư từ phòng ban:

```java
public class YeuCauCapPhatDAM extends AbstractDAM<YeuCauCapPhat, String> {

    public YeuCauCapPhatDAM(DataSource dataSource) {
        super(dataSource);
    }

    public Stream<YeuCauCapPhat> getByPhongBan(String maPB) throws Exception {
        Connection conn = getConnection();
        PreparedStatement stmt = conn.prepareStatement("SELECT * FROM yeu_cau_cap_phat WHERE ma_phong_ban = ?");
        stmt.setString(1, maPB);
        ResultSet rs = stmt.executeQuery();
        return StreamSupport.stream(new Spliterators.AbstractSpliterator<YeuCauCapPhat>(Long.MAX_VALUE, Spliterator.ORDERED) {
            @Override
            public boolean tryAdvance(Consumer<? super YeuCauCapPhat> action) {
                try {
                    if (!rs.next()) return false;
                    action.accept(createEntity(rs));
                    return true;
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
        }, false).onClose(() -> mutedClose(conn, stmt, rs));
    }

    @Override
    public Stream<YeuCauCapPhat> getAll() throws Exception {
        Connection conn = getConnection();
        PreparedStatement stmt = conn.prepareStatement("SELECT * FROM yeu_cau_cap_phat ORDER BY ngay_yeu_cau DESC");
        ResultSet rs = stmt.executeQuery();
        return StreamSupport.stream(new Spliterators.AbstractSpliterator<YeuCauCapPhat>(Long.MAX_VALUE, Spliterator.ORDERED) {
            @Override
            public boolean tryAdvance(Consumer<? super YeuCauCapPhat> action) {
                try {
                    if (!rs.next()) return false;
                    action.accept(createEntity(rs));
                    return true;
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
        }, false).onClose(() -> mutedClose(conn, stmt, rs));
    }

    @Override
    public Optional<YeuCauCapPhat> getById(String id) throws Exception {
        String sql = "SELECT * FROM yeu_cau_cap_phat WHERE ma_yeu_cau = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(createEntity(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean add(YeuCauCapPhat yc) throws Exception {
        String sql = "INSERT INTO yeu_cau_cap_phat (ma_yeu_cau, ma_phong_ban, ma_nv_yeu_cau, ngay_mong_muon_nhan, muc_dich_su_dung, trang_thai) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, yc.getMaYeuCau());
            stmt.setString(2, yc.getMaPhongBan());
            stmt.setString(3, yc.getMaNvYeuCau());
            stmt.setDate(4, yc.getNgayMongMuonNhan() != null ? java.sql.Date.valueOf(yc.getNgayMongMuonNhan()) : null);
            stmt.setString(5, yc.getMucDichSuDung());
            stmt.setString(6, yc.getTrangThai().name());
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public boolean update(YeuCauCapPhat yc) throws Exception {
        String sql = "UPDATE yeu_cau_cap_phat SET trang_thai = ?, ly_do_tu_choi = ? WHERE ma_yeu_cau = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, yc.getTrangThai().name());
            stmt.setString(2, yc.getLyDoTuChoi());
            stmt.setString(3, yc.getMaYeuCau());
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public boolean delete(YeuCauCapPhat yc) throws Exception {
        String sql = "UPDATE yeu_cau_cap_phat SET trang_thai = 'DA_HUY' WHERE ma_yeu_cau = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, yc.getMaYeuCau());
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    protected YeuCauCapPhat createEntity(ResultSet rs) throws SQLException {
        YeuCauCapPhat yc = new YeuCauCapPhat();
        yc.setMaYeuCau(rs.getString("ma_yeu_cau"));
        yc.setMaPhongBan(rs.getString("ma_phong_ban"));
        yc.setMaNvYeuCau(rs.getString("ma_nv_yeu_cau"));
        yc.setNgayYeuCau(rs.getTimestamp("ngay_yeu_cau"));
        java.sql.Date ngayNhan = rs.getDate("ngay_mong_muon_nhan");
        yc.setNgayMongMuonNhan(ngayNhan != null ? ngayNhan.toLocalDate() : null);
        yc.setMucDichSuDung(rs.getString("muc_dich_su_dung"));
        yc.setLyDoTuChoi(rs.getString("ly_do_tu_choi"));
        yc.setTrangThai(TrangThaiYeuCau.valueOf(rs.getString("trang_thai")));
        return yc;
    }
}
```

---

## Biểu đồ Lớp DAM Chi tiết Rendered

![Biểu đồ Lớp DAM](../diagrams/dam-classes.png)

## File nguồn PlantUML
Sơ đồ PlantUML hoàn chỉnh: [dam-classes.puml](../plantuml/dam-classes.puml).
Render đồ họa bằng script: [render-diagrams.bat](../scripts/render-diagrams.bat) (cấu hình `%PLANTUML_JAR%`).
