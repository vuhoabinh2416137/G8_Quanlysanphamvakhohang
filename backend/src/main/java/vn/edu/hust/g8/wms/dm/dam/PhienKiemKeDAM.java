package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.common.LoaiChenhLech;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.MucKiemKe;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.PhienKiemKe;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class PhienKiemKeDAM extends AbstractDAM<PhienKiemKe, String> {

    private static final String BASE_SELECT = """
            SELECT p.ma_phien, p.ma_kho, k.ten_kho, p.truong_ban_kk, nv.ho_ten AS ten_truong_ban_kk,
                   p.thanh_vien_ban_kk, p.ngay_bat_dau, p.ngay_hoan_tat, p.pham_vi, p.trang_thai
            FROM phien_kiem_ke p
            JOIN kho k ON k.ma_kho = p.ma_kho
            LEFT JOIN nhan_vien nv ON nv.ma_nv = p.truong_ban_kk
            """;

    private final JdbcTemplate jdbcTemplate;

    public PhienKiemKeDAM(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        super(dataSource);
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<PhienKiemKe> getAll() {
        return queryList(BASE_SELECT + " ORDER BY p.ngay_bat_dau DESC, p.ma_phien DESC");
    }

    public List<PhienKiemKe> findFiltered(String maKho, String trangThai) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (maKho != null && !maKho.isBlank()) {
            sql.append(" AND p.ma_kho = ? ");
            params.add(maKho.trim());
        }
        if (trangThai != null && !trangThai.isBlank()) {
            sql.append(" AND p.trang_thai = ? ");
            params.add(trangThai.trim());
        }
        sql.append(" ORDER BY p.ngay_bat_dau DESC, p.ma_phien DESC ");
        return queryList(sql.toString(), params.toArray());
    }

    @Override
    public Optional<PhienKiemKe> getById(String maPhien) {
        Optional<PhienKiemKe> opt = queryOne(BASE_SELECT + " WHERE p.ma_phien = ?", maPhien);
        opt.ifPresent(p -> {
            p.setItems(findItemsByMaPhien(p.getMaPhien()));
            p.setPhieuCanBangCodes(findBalanceDocCodes(p.getMaPhien()));
        });
        return opt;
    }

    public List<MucKiemKe> findItemsByMaPhien(String maPhien) {
        String sql = """
                SELECT m.id, m.ma_phien, m.ma_vt, vt.ten_vt, vt.don_vi_tinh,
                       m.so_luong_so_sach, m.so_luong_thuc_te, m.chenh_lech, m.ly_do_chenh_lech
                FROM muc_kiem_ke m
                JOIN vat_tu vt ON vt.ma_vt = m.ma_vt
                WHERE m.ma_phien = ?
                ORDER BY m.id ASC
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            MucKiemKe item = new MucKiemKe();
            item.setId(rs.getLong("id"));
            item.setMaPhien(rs.getString("ma_phien"));
            item.setMaVt(rs.getString("ma_vt"));
            item.setTenVt(rs.getString("ten_vt"));
            item.setDonViTinh(rs.getString("don_vi_tinh"));
            item.setSoLuongSoSach(rs.getInt("so_luong_so_sach"));
            item.setSoLuongThucTe(rs.getInt("so_luong_thuc_te"));
            int diff = rs.getInt("chenh_lech");
            item.setChenhLech(diff);
            item.setLoaiChenhLech(LoaiChenhLech.fromDelta(diff).name());
            item.setLyDoChenhLech(rs.getString("ly_do_chenh_lech"));
            return item;
        }, maPhien);
    }

    public List<String> findBalanceDocCodes(String maPhien) {
        List<String> codes = new ArrayList<>();
        codes.addAll(jdbcTemplate.queryForList(
                "SELECT ma_phieu_nhap FROM phieu_nhap_kho WHERE ma_phien_kiem_ke = ? ORDER BY ma_phieu_nhap",
                String.class,
                maPhien
        ));
        codes.addAll(jdbcTemplate.queryForList(
                "SELECT ma_phieu_xuat FROM phieu_xuat_kho WHERE ma_phien_kiem_ke = ? ORDER BY ma_phieu_xuat",
                String.class,
                maPhien
        ));
        return codes;
    }

    @Override
    public boolean add(PhienKiemKe entity) {
        String sql = """
                INSERT INTO phien_kiem_ke
                (ma_phien, ma_kho, truong_ban_kk, thanh_vien_ban_kk, ngay_bat_dau, ngay_hoan_tat, pham_vi, trang_thai)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        Timestamp startTs = entity.getNgayBatDau() != null
                ? Timestamp.valueOf(entity.getNgayBatDau())
                : new Timestamp(System.currentTimeMillis());
        Timestamp endTs = entity.getNgayHoanTat() != null
                ? Timestamp.valueOf(entity.getNgayHoanTat())
                : null;
        return executeUpdate(
                sql,
                entity.getMaPhien(),
                entity.getMaKho(),
                entity.getTruongBanKk(),
                entity.getThanhVienBanKk(),
                startTs,
                endTs,
                entity.getPhamVi(),
                entity.getTrangThai()
        ) > 0;
    }

    /**
     * Chụp ảnh tồn kho hiện tại vào bảng muc_kiem_ke (KHÔNG chèn cột sinh tự động chenh_lech).
     */
    public int snapshotTonKhoToMucKiemKe(String maPhien, String maKho) {
        String sql = """
                INSERT INTO muc_kiem_ke (ma_phien, ma_vt, so_luong_so_sach, so_luong_thuc_te, ly_do_chenh_lech)
                SELECT ?, tk.ma_vt, tk.so_luong_thuc_te, tk.so_luong_thuc_te, NULL
                FROM ton_kho tk
                WHERE tk.ma_kho = ?
                ORDER BY tk.ma_vt ASC
                """;
        return jdbcTemplate.update(sql, maPhien, maKho);
    }

    public int updateMucKiemKeCount(String maPhien, String maVt, int soLuongThucTe, String lyDoChenhLech) {
        String sql = """
                UPDATE muc_kiem_ke
                SET so_luong_thuc_te = ?, ly_do_chenh_lech = ?
                WHERE ma_phien = ? AND ma_vt = ?
                """;
        return jdbcTemplate.update(sql, soLuongThucTe, lyDoChenhLech, maPhien, maVt);
    }

    public int updateTrangThai(String maPhien, String trangThai, LocalDateTime ngayHoanTat) {
        String sql = "UPDATE phien_kiem_ke SET trang_thai = ?, ngay_hoan_tat = ? WHERE ma_phien = ?";
        Timestamp ts = ngayHoanTat != null ? Timestamp.valueOf(ngayHoanTat) : null;
        return executeUpdate(sql, trangThai, ts, maPhien);
    }

    @Override
    public boolean update(PhienKiemKe entity) {
        return updateTrangThai(entity.getMaPhien(), entity.getTrangThai(), entity.getNgayHoanTat()) > 0;
    }

    @Override
    public boolean delete(PhienKiemKe entity) {
        return updateTrangThai(entity.getMaPhien(), "DA_HUY", LocalDateTime.now()) > 0;
    }

    public boolean hasActiveSessionForKho(String maKho) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM phien_kiem_ke WHERE ma_kho = ? AND trang_thai IN ('MOI_TAO', 'DANG_KIEM_DEM', 'CHO_DUYET_KQ')",
                Integer.class,
                maKho
        );
        return count != null && count > 0;
    }

    public boolean existsKho(String maKho) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kho WHERE ma_kho = ?", Integer.class, maKho);
        return count != null && count > 0;
    }

    public Optional<String> findMaNvByUsername(String tenDangNhap) {
        List<String> list = jdbcTemplate.query(
                "SELECT ma_nv FROM tai_khoan WHERE ten_dang_nhap = ?",
                (rs, rowNum) -> rs.getString("ma_nv"),
                tenDangNhap
        );
        return list.stream().findFirst();
    }

    @Override
    protected PhienKiemKe createEntity(ResultSet rs) throws SQLException {
        PhienKiemKe p = new PhienKiemKe();
        p.setMaPhien(rs.getString("ma_phien"));
        p.setMaKho(rs.getString("ma_kho"));
        p.setTenKho(rs.getString("ten_kho"));
        p.setTruongBanKk(rs.getString("truong_ban_kk"));
        p.setTenTruongBanKk(rs.getString("ten_truong_ban_kk"));
        p.setThanhVienBanKk(rs.getString("thanh_vien_ban_kk"));
        Timestamp start = rs.getTimestamp("ngay_bat_dau");
        if (start != null) {
            p.setNgayBatDau(start.toLocalDateTime());
        }
        Timestamp end = rs.getTimestamp("ngay_hoan_tat");
        if (end != null) {
            p.setNgayHoanTat(end.toLocalDateTime());
        }
        p.setPhamVi(rs.getString("pham_vi"));
        p.setTrangThai(rs.getString("trang_thai"));
        return p;
    }
}
