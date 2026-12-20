package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.quantri.PhongBan;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class PhongBanDAM extends AbstractDAM<PhongBan, String> {

    public PhongBanDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<PhongBan> getAll() {
        return queryList("SELECT ma_phong_ban, ten_phong_ban, dien_thoai, dia_diem, han_muc_ky, trang_thai FROM phong_ban ORDER BY ma_phong_ban");
    }

    @Override
    public Optional<PhongBan> getById(String id) {
        return queryOne("SELECT ma_phong_ban, ten_phong_ban, dien_thoai, dia_diem, han_muc_ky, trang_thai FROM phong_ban WHERE ma_phong_ban = ?", id);
    }

    @Override
    public boolean add(PhongBan entity) {
        return executeUpdate(
                "INSERT INTO phong_ban (ma_phong_ban, ten_phong_ban, dien_thoai, dia_diem, han_muc_ky, trang_thai) VALUES (?, ?, ?, ?, ?, ?)",
                entity.getMaPhongBan(),
                entity.getTenPhongBan(),
                entity.getDienThoai(),
                entity.getDiaDiem(),
                entity.getHanMucKy() != null ? entity.getHanMucKy() : BigDecimal.ZERO,
                entity.getTrangThai() != null ? entity.getTrangThai() : "HOAT_DONG"
        ) > 0;
    }

    @Override
    public boolean update(PhongBan entity) {
        return executeUpdate(
                "UPDATE phong_ban SET ten_phong_ban = ?, dien_thoai = ?, dia_diem = ?, han_muc_ky = ?, trang_thai = ? WHERE ma_phong_ban = ?",
                entity.getTenPhongBan(),
                entity.getDienThoai(),
                entity.getDiaDiem(),
                entity.getHanMucKy() != null ? entity.getHanMucKy() : BigDecimal.ZERO,
                entity.getTrangThai() != null ? entity.getTrangThai() : "HOAT_DONG",
                entity.getMaPhongBan()
        ) > 0;
    }

    @Override
    public boolean delete(PhongBan entity) {
        return executeUpdate("DELETE FROM phong_ban WHERE ma_phong_ban = ?", entity.getMaPhongBan()) > 0;
    }

    public boolean isReferenced(String maPhongBan) {
        return countRef("SELECT COUNT(*) FROM nhan_vien WHERE ma_phong_ban = ?", maPhongBan) > 0
                || countRef("SELECT COUNT(*) FROM yeu_cau_cap_phat WHERE ma_phong_ban = ?", maPhongBan) > 0
                || countRef("SELECT COUNT(*) FROM phieu_xuat_kho WHERE ma_phong_ban_nhan = ?", maPhongBan) > 0;
    }

    private int countRef(String sql, String id) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, id);
            rs = stmt.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi kiểm tra tham chiếu phòng ban: " + ex.getMessage(), ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    @Override
    protected PhongBan createEntity(ResultSet rs) throws SQLException {
        return new PhongBan(
                rs.getString("ma_phong_ban"),
                rs.getString("ten_phong_ban"),
                rs.getString("dien_thoai"),
                rs.getString("dia_diem"),
                rs.getBigDecimal("han_muc_ky"),
                rs.getString("trang_thai")
        );
    }
}
