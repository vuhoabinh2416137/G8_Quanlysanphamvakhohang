package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.vanhanhkho.MucXuatKho;
import vn.edu.hust.g8.wms.pd.vanhanhkho.PhieuXuatKho;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class PhieuXuatKhoDAM extends AbstractDAM<PhieuXuatKho, String> {

    public record YeuCauInfo(String maYeuCau, String maPhongBan, String trangThai, String maKhoDuyet) {
    }

    private static final String BASE_SELECT = """
            SELECT p.ma_phieu_xuat, p.ma_kho, k.ten_kho, p.ma_yeu_cau,
                   p.ma_kho_nhan, kn.ten_kho AS ten_kho_nhan,
                   p.ma_phong_ban_nhan, pb.ten_phong_ban AS ten_phong_ban_nhan,
                   p.ma_nv_xuat, nv.ho_ten AS ten_nv_xuat,
                   p.ma_phien_kiem_ke, p.ly_do_xuat, p.ngay_xuat,
                   p.ma_bbbg, p.thoi_gian_ky_nhan, p.xac_nhan_hai_ben,
                   p.ghi_chu, p.trang_thai
            FROM phieu_xuat_kho p
            JOIN kho k ON k.ma_kho = p.ma_kho
            LEFT JOIN kho kn ON kn.ma_kho = p.ma_kho_nhan
            LEFT JOIN phong_ban pb ON pb.ma_phong_ban = p.ma_phong_ban_nhan
            LEFT JOIN nhan_vien nv ON nv.ma_nv = p.ma_nv_xuat
            """;

    public PhieuXuatKhoDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<PhieuXuatKho> getAll() {
        return queryList(BASE_SELECT + " ORDER BY p.ngay_xuat DESC, p.ma_phieu_xuat DESC");
    }

    public List<PhieuXuatKho> findFiltered(String maKho, String lyDoXuat, String maYeuCau) {
        return findFiltered(maKho, lyDoXuat, maYeuCau, null);
    }

    public List<PhieuXuatKho> findFiltered(String maKho, String lyDoXuat, String maYeuCau, String maPhongBanNhan) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (maKho != null && !maKho.isBlank()) {
            sql.append(" AND p.ma_kho = ? ");
            params.add(maKho.trim());
        }
        if (lyDoXuat != null && !lyDoXuat.isBlank()) {
            sql.append(" AND p.ly_do_xuat = ? ");
            params.add(lyDoXuat.trim());
        }
        if (maYeuCau != null && !maYeuCau.isBlank()) {
            sql.append(" AND p.ma_yeu_cau = ? ");
            params.add(maYeuCau.trim());
        }
        if (maPhongBanNhan != null && !maPhongBanNhan.isBlank()) {
            sql.append(" AND p.ma_phong_ban_nhan = ? ");
            params.add(maPhongBanNhan.trim());
        }
        sql.append(" ORDER BY p.ngay_xuat DESC, p.ma_phieu_xuat DESC ");
        return queryList(sql.toString(), params.toArray());
    }

    @Override
    public Optional<PhieuXuatKho> getById(String maPhieuXuat) {
        Optional<PhieuXuatKho> opt = queryOne(BASE_SELECT + " WHERE p.ma_phieu_xuat = ?", maPhieuXuat);
        opt.ifPresent(p -> p.setItems(findItemsByMaPhieuXuat(p.getMaPhieuXuat())));
        return opt;
    }

    public Optional<PhieuXuatKho> findForUpdate(String maPhieuXuat) {
        Optional<String> lockedId = queryMappedOne(
                "SELECT ma_phieu_xuat FROM phieu_xuat_kho WHERE ma_phieu_xuat = ? FOR UPDATE",
                rs -> rs.getString("ma_phieu_xuat"),
                maPhieuXuat
        );
        if (lockedId.isEmpty()) {
            return Optional.empty();
        }
        return getById(lockedId.get());
    }

    public List<MucXuatKho> findItemsByMaPhieuXuat(String maPhieuXuat) {
        String sql = """
                SELECT m.id, m.ma_phieu_xuat, m.ma_vt, vt.ten_vt, vt.don_vi_tinh,
                       m.ma_vi_tri, m.so_luong_duyet, m.so_luong_thuc_xuat, m.ghi_chu
                FROM muc_xuat_kho m
                JOIN vat_tu vt ON vt.ma_vt = m.ma_vt
                WHERE m.ma_phieu_xuat = ?
                ORDER BY m.id ASC
                """;
        return queryMappedList(sql, rs -> {
            MucXuatKho item = new MucXuatKho();
            item.setId(rs.getLong("id"));
            item.setMaPhieuXuat(rs.getString("ma_phieu_xuat"));
            item.setMaVt(rs.getString("ma_vt"));
            item.setTenVt(rs.getString("ten_vt"));
            item.setDonViTinh(rs.getString("don_vi_tinh"));
            item.setMaViTri(rs.getString("ma_vi_tri"));
            item.setSoLuongDuyet(rs.getInt("so_luong_duyet"));
            item.setSoLuongThucXuat(rs.getInt("so_luong_thuc_xuat"));
            item.setGhiChu(rs.getString("ghi_chu"));
            return item;
        }, maPhieuXuat);
    }

    @Override
    public boolean add(PhieuXuatKho entity) {
        String insertHeader = """
                INSERT INTO phieu_xuat_kho
                (ma_phieu_xuat, ma_kho, ma_yeu_cau, ma_kho_nhan, ma_phong_ban_nhan, ma_nv_xuat,
                 ma_phien_kiem_ke, ly_do_xuat, ngay_xuat, ma_bbbg, thoi_gian_ky_nhan, xac_nhan_hai_ben,
                 ghi_chu, trang_thai)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        Timestamp ngayXuatTs = entity.getNgayXuat() != null
                ? Timestamp.valueOf(entity.getNgayXuat())
                : new Timestamp(System.currentTimeMillis());
        Timestamp kyNhanTs = entity.getThoiGianKyNhan() != null
                ? Timestamp.valueOf(entity.getThoiGianKyNhan())
                : null;
        int rows = executeUpdate(
                insertHeader,
                entity.getMaPhieuXuat(),
                entity.getMaKho(),
                entity.getMaYeuCau(),
                entity.getMaKhoNhan(),
                entity.getMaPhongBanNhan(),
                entity.getMaNvXuat(),
                entity.getMaPhienKiemKe(),
                entity.getLyDoXuat(),
                ngayXuatTs,
                entity.getMaBbbg(),
                kyNhanTs,
                entity.isXacNhanHaiBen(),
                entity.getGhiChu(),
                entity.getTrangThai() != null ? entity.getTrangThai() : "DA_XAC_NHAN"
        );
        if (entity.getItems() != null && !entity.getItems().isEmpty()) {
            String insertItem = """
                    INSERT INTO muc_xuat_kho
                    (ma_phieu_xuat, ma_vt, ma_vi_tri, so_luong_duyet, so_luong_thuc_xuat, ghi_chu)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """;
            for (MucXuatKho item : entity.getItems()) {
                executeUpdate(
                        insertItem,
                        entity.getMaPhieuXuat(),
                        item.getMaVt(),
                        item.getMaViTri(),
                        item.getSoLuongDuyet(),
                        item.getSoLuongThucXuat(),
                        item.getGhiChu()
                );
            }
        }
        return rows > 0;
    }

    @Override
    public boolean update(PhieuXuatKho entity) {
        String sql = "UPDATE phieu_xuat_kho SET ghi_chu = ?, trang_thai = ? WHERE ma_phieu_xuat = ?";
        return executeUpdate(sql, entity.getGhiChu(), entity.getTrangThai(), entity.getMaPhieuXuat()) > 0;
    }

    @Override
    public boolean delete(PhieuXuatKho entity) {
        return cancelExport(entity.getMaPhieuXuat()) > 0;
    }

    public int confirmHandover(String maPhieuXuat, LocalDateTime thoiGianKyNhan) {
        String sql = """
                UPDATE phieu_xuat_kho
                SET trang_thai = 'DA_XAC_NHAN', xac_nhan_hai_ben = TRUE, thoi_gian_ky_nhan = ?
                WHERE ma_phieu_xuat = ?
                """;
        return executeUpdate(sql, Timestamp.valueOf(thoiGianKyNhan), maPhieuXuat);
    }

    public int cancelExport(String maPhieuXuat) {
        return executeUpdate("UPDATE phieu_xuat_kho SET trang_thai = 'DA_HUY' WHERE ma_phieu_xuat = ?", maPhieuXuat);
    }

    public boolean hasActiveExportForYeuCau(String maYeuCau) {
        return queryInt(
                "SELECT COUNT(*) FROM phieu_xuat_kho WHERE ma_yeu_cau = ? AND trang_thai IN ('MOI_TAO', 'DA_XAC_NHAN')",
                maYeuCau
        ) > 0;
    }

    public Optional<YeuCauInfo> findYeuCauInfo(String maYeuCau) {
        return queryMappedOne(
                "SELECT ma_yeu_cau, ma_phong_ban, trang_thai, ma_kho_duyet FROM yeu_cau_cap_phat WHERE ma_yeu_cau = ?",
                rs -> new YeuCauInfo(
                        rs.getString("ma_yeu_cau"),
                        rs.getString("ma_phong_ban"),
                        rs.getString("trang_thai"),
                        rs.getString("ma_kho_duyet")
                ),
                maYeuCau
        );
    }

    public Optional<YeuCauInfo> findYeuCauInfoForUpdate(String maYeuCau) {
        return queryMappedOne(
                "SELECT ma_yeu_cau, ma_phong_ban, trang_thai, ma_kho_duyet FROM yeu_cau_cap_phat WHERE ma_yeu_cau = ? FOR UPDATE",
                rs -> new YeuCauInfo(
                        rs.getString("ma_yeu_cau"),
                        rs.getString("ma_phong_ban"),
                        rs.getString("trang_thai"),
                        rs.getString("ma_kho_duyet")
                ),
                maYeuCau
        );
    }

    public Optional<Integer> findChiTietYeuCauDuyet(String maYeuCau, String maVt) {
        return queryMappedOne(
                "SELECT so_luong_duyet FROM chi_tiet_yeu_cau WHERE ma_yeu_cau = ? AND ma_vt = ?",
                rs -> rs.getInt("so_luong_duyet"),
                maYeuCau,
                maVt
        );
    }

    public Map<String, Integer> findAllChiTietYeuCauDuyet(String maYeuCau) {
        List<Map.Entry<String, Integer>> rows = queryMappedList(
                "SELECT ma_vt, so_luong_duyet FROM chi_tiet_yeu_cau WHERE ma_yeu_cau = ? ORDER BY id ASC",
                rs -> Map.entry(rs.getString("ma_vt"), rs.getInt("so_luong_duyet")),
                maYeuCau
        );
        Map<String, Integer> map = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : rows) {
            map.put(entry.getKey(), entry.getValue());
        }
        return map;
    }

    public int updateYeuCauTrangThai(String maYeuCau, String trangThai) {
        return executeUpdate(
                "UPDATE yeu_cau_cap_phat SET trang_thai = ? WHERE ma_yeu_cau = ?",
                trangThai,
                maYeuCau
        );
    }

    public boolean existsKho(String maKho) {
        return queryInt("SELECT COUNT(*) FROM kho WHERE ma_kho = ?", maKho) > 0;
    }

    public Optional<String> findVatTuTrangThai(String maVt) {
        return queryMappedOne(
                "SELECT trang_thai FROM vat_tu WHERE ma_vt = ?",
                rs -> rs.getString("trang_thai"),
                maVt
        );
    }

    public boolean existsViTriInKho(String maViTri, String maKho) {
        return queryInt(
                "SELECT COUNT(*) FROM vi_tri_kho WHERE ma_vi_tri = ? AND ma_kho = ?",
                maViTri,
                maKho
        ) > 0;
    }

    public Optional<String> findMaNvByUsername(String tenDangNhap) {
        return queryMappedOne(
                "SELECT ma_nv FROM tai_khoan WHERE ten_dang_nhap = ?",
                rs -> rs.getString("ma_nv"),
                tenDangNhap
        );
    }

    @Override
    protected PhieuXuatKho createEntity(ResultSet rs) throws SQLException {
        PhieuXuatKho p = new PhieuXuatKho();
        p.setMaPhieuXuat(rs.getString("ma_phieu_xuat"));
        p.setMaKho(rs.getString("ma_kho"));
        p.setTenKho(rs.getString("ten_kho"));
        p.setMaYeuCau(rs.getString("ma_yeu_cau"));
        p.setMaKhoNhan(rs.getString("ma_kho_nhan"));
        p.setTenKhoNhan(rs.getString("ten_kho_nhan"));
        p.setMaPhongBanNhan(rs.getString("ma_phong_ban_nhan"));
        p.setTenPhongBanNhan(rs.getString("ten_phong_ban_nhan"));
        p.setMaNvXuat(rs.getString("ma_nv_xuat"));
        p.setTenNvXuat(rs.getString("ten_nv_xuat"));
        p.setMaPhienKiemKe(rs.getString("ma_phien_kiem_ke"));
        p.setLyDoXuat(rs.getString("ly_do_xuat"));
        Timestamp ngayXuat = rs.getTimestamp("ngay_xuat");
        if (ngayXuat != null) {
            p.setNgayXuat(ngayXuat.toLocalDateTime());
        }
        p.setMaBbbg(rs.getString("ma_bbbg"));
        Timestamp kyNhan = rs.getTimestamp("thoi_gian_ky_nhan");
        if (kyNhan != null) {
            p.setThoiGianKyNhan(kyNhan.toLocalDateTime());
        }
        p.setXacNhanHaiBen(rs.getBoolean("xac_nhan_hai_ben"));
        p.setGhiChu(rs.getString("ghi_chu"));
        p.setTrangThai(rs.getString("trang_thai"));
        return p;
    }
}
