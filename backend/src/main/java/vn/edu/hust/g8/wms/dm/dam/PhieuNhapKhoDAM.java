package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.vanhanhkho.MucNhapKho;
import vn.edu.hust.g8.wms.pd.vanhanhkho.PhieuNhapKho;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class PhieuNhapKhoDAM extends AbstractDAM<PhieuNhapKho, String> {

    private static final String BASE_SELECT = """
            SELECT p.ma_phieu_nhap, p.ma_kho, k.ten_kho, p.ma_kho_nguon, kn.ten_kho AS ten_kho_nguon,
                   p.ma_nv_nhap, nv.ho_ten AS ten_nv_nhap, p.ma_phien_kiem_ke,
                   p.ly_do_nhap, p.ngay_nhap, p.ghi_chu, p.trang_thai
            FROM phieu_nhap_kho p
            JOIN kho k ON k.ma_kho = p.ma_kho
            LEFT JOIN kho kn ON kn.ma_kho = p.ma_kho_nguon
            LEFT JOIN nhan_vien nv ON nv.ma_nv = p.ma_nv_nhap
            """;

    private final JdbcTemplate jdbcTemplate;

    public PhieuNhapKhoDAM(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        super(dataSource);
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<PhieuNhapKho> getAll() {
        return queryList(BASE_SELECT + " ORDER BY p.ngay_nhap DESC, p.ma_phieu_nhap DESC");
    }

    public List<PhieuNhapKho> findFiltered(String maKho, String lyDoNhap) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (maKho != null && !maKho.isBlank()) {
            sql.append(" AND p.ma_kho = ? ");
            params.add(maKho.trim());
        }
        if (lyDoNhap != null && !lyDoNhap.isBlank()) {
            sql.append(" AND p.ly_do_nhap = ? ");
            params.add(lyDoNhap.trim());
        }
        sql.append(" ORDER BY p.ngay_nhap DESC, p.ma_phieu_nhap DESC ");
        return queryList(sql.toString(), params.toArray());
    }

    @Override
    public Optional<PhieuNhapKho> getById(String maPhieuNhap) {
        Optional<PhieuNhapKho> opt = queryOne(BASE_SELECT + " WHERE p.ma_phieu_nhap = ?", maPhieuNhap);
        opt.ifPresent(p -> p.setItems(findItemsByMaPhieuNhap(p.getMaPhieuNhap())));
        return opt;
    }

    public List<MucNhapKho> findItemsByMaPhieuNhap(String maPhieuNhap) {
        String sql = """
                SELECT m.id, m.ma_phieu_nhap, m.ma_vt, vt.ten_vt, vt.don_vi_tinh,
                       m.ma_vi_tri, m.so_luong_giao, m.so_luong_thuc_nhan, m.ghi_chu
                FROM muc_nhap_kho m
                JOIN vat_tu vt ON vt.ma_vt = m.ma_vt
                WHERE m.ma_phieu_nhap = ?
                ORDER BY m.id ASC
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            MucNhapKho item = new MucNhapKho();
            item.setId(rs.getLong("id"));
            item.setMaPhieuNhap(rs.getString("ma_phieu_nhap"));
            item.setMaVt(rs.getString("ma_vt"));
            item.setTenVt(rs.getString("ten_vt"));
            item.setDonViTinh(rs.getString("don_vi_tinh"));
            item.setMaViTri(rs.getString("ma_vi_tri"));
            item.setSoLuongGiao(rs.getInt("so_luong_giao"));
            item.setSoLuongThucNhan(rs.getInt("so_luong_thuc_nhan"));
            item.setGhiChu(rs.getString("ghi_chu"));
            return item;
        }, maPhieuNhap);
    }

    @Override
    public boolean add(PhieuNhapKho entity) {
        String insertHeader = """
                INSERT INTO phieu_nhap_kho
                (ma_phieu_nhap, ma_kho, ma_kho_nguon, ma_nv_nhap, ma_phien_kiem_ke, ly_do_nhap, ngay_nhap, ghi_chu, trang_thai)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        Timestamp ts = entity.getNgayNhap() != null
                ? Timestamp.valueOf(entity.getNgayNhap())
                : new Timestamp(System.currentTimeMillis());
        int rows = executeUpdate(
                insertHeader,
                entity.getMaPhieuNhap(),
                entity.getMaKho(),
                entity.getMaKhoNguon(),
                entity.getMaNvNhap(),
                entity.getMaPhienKiemKe(),
                entity.getLyDoNhap(),
                ts,
                entity.getGhiChu(),
                entity.getTrangThai() != null ? entity.getTrangThai() : "DA_XAC_NHAN"
        );
        if (entity.getItems() != null && !entity.getItems().isEmpty()) {
            String insertItem = """
                    INSERT INTO muc_nhap_kho
                    (ma_phieu_nhap, ma_vt, ma_vi_tri, so_luong_giao, so_luong_thuc_nhan, ghi_chu)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """;
            for (MucNhapKho item : entity.getItems()) {
                jdbcTemplate.update(
                        insertItem,
                        entity.getMaPhieuNhap(),
                        item.getMaVt(),
                        item.getMaViTri(),
                        item.getSoLuongGiao(),
                        item.getSoLuongThucNhan(),
                        item.getGhiChu()
                );
            }
        }
        return rows > 0;
    }

    @Override
    public boolean update(PhieuNhapKho entity) {
        String sql = "UPDATE phieu_nhap_kho SET ghi_chu = ?, trang_thai = ? WHERE ma_phieu_nhap = ?";
        return executeUpdate(sql, entity.getGhiChu(), entity.getTrangThai(), entity.getMaPhieuNhap()) > 0;
    }

    @Override
    public boolean delete(PhieuNhapKho entity) {
        String sql = "UPDATE phieu_nhap_kho SET trang_thai = 'DA_HUY' WHERE ma_phieu_nhap = ?";
        return executeUpdate(sql, entity.getMaPhieuNhap()) > 0;
    }

    public boolean existsKho(String maKho) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kho WHERE ma_kho = ?", Integer.class, maKho);
        return count != null && count > 0;
    }

    public Optional<String> findVatTuTrangThai(String maVt) {
        List<String> list = jdbcTemplate.query(
                "SELECT trang_thai FROM vat_tu WHERE ma_vt = ?",
                (rs, rowNum) -> rs.getString("trang_thai"),
                maVt
        );
        return list.stream().findFirst();
    }

    public boolean existsViTriInKho(String maViTri, String maKho) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vi_tri_kho WHERE ma_vi_tri = ? AND ma_kho = ?",
                Integer.class,
                maViTri,
                maKho
        );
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
    protected PhieuNhapKho createEntity(ResultSet rs) throws SQLException {
        PhieuNhapKho p = new PhieuNhapKho();
        p.setMaPhieuNhap(rs.getString("ma_phieu_nhap"));
        p.setMaKho(rs.getString("ma_kho"));
        p.setTenKho(rs.getString("ten_kho"));
        p.setMaKhoNguon(rs.getString("ma_kho_nguon"));
        p.setTenKhoNguon(rs.getString("ten_kho_nguon"));
        p.setMaNvNhap(rs.getString("ma_nv_nhap"));
        p.setTenNvNhap(rs.getString("ten_nv_nhap"));
        p.setMaPhienKiemKe(rs.getString("ma_phien_kiem_ke"));
        p.setLyDoNhap(rs.getString("ly_do_nhap"));
        Timestamp ngayNhap = rs.getTimestamp("ngay_nhap");
        if (ngayNhap != null) {
            p.setNgayNhap(ngayNhap.toLocalDateTime());
        }
        p.setGhiChu(rs.getString("ghi_chu"));
        p.setTrangThai(rs.getString("trang_thai"));
        return p;
    }
}
