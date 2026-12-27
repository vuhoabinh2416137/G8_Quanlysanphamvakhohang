package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.quantri.NhanVien;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class NhanVienDAM extends AbstractDAM<NhanVien, String> {

    public NhanVienDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<NhanVien> getAll() {
        return queryList("SELECT ma_nv, ho_ten, cccd, email, dien_thoai, chuc_vu, ma_phong_ban, trang_thai FROM nhan_vien ORDER BY ma_nv");
    }

    @Override
    public Optional<NhanVien> getById(String id) {
        return queryOne("SELECT ma_nv, ho_ten, cccd, email, dien_thoai, chuc_vu, ma_phong_ban, trang_thai FROM nhan_vien WHERE ma_nv = ?", id);
    }

    @Override
    public boolean add(NhanVien entity) {
        return executeUpdate(
                "INSERT INTO nhan_vien (ma_nv, ho_ten, cccd, email, dien_thoai, chuc_vu, ma_phong_ban, trang_thai) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                entity.getMaNv(),
                entity.getHoTen(),
                entity.getCccd(),
                entity.getEmail(),
                entity.getDienThoai(),
                entity.getChucVu(),
                entity.getMaPhongBan(),
                entity.getTrangThai() != null ? entity.getTrangThai() : "DANG_LAM_VIEC"
        ) > 0;
    }

    @Override
    public boolean update(NhanVien entity) {
        return executeUpdate(
                "UPDATE nhan_vien SET ho_ten = ?, cccd = ?, email = ?, dien_thoai = ?, chuc_vu = ?, ma_phong_ban = ?, trang_thai = ? WHERE ma_nv = ?",
                entity.getHoTen(),
                entity.getCccd(),
                entity.getEmail(),
                entity.getDienThoai(),
                entity.getChucVu(),
                entity.getMaPhongBan(),
                entity.getTrangThai() != null ? entity.getTrangThai() : "DANG_LAM_VIEC",
                entity.getMaNv()
        ) > 0;
    }

    @Override
    public boolean delete(NhanVien entity) {
        return executeUpdate("DELETE FROM nhan_vien WHERE ma_nv = ?", entity.getMaNv()) > 0;
    }

    public boolean existsByCccd(String cccd, String excludeMaNv) {
        return existsByField("cccd", cccd != null ? cccd.trim() : null, excludeMaNv, false);
    }

    public boolean existsByEmail(String email, String excludeMaNv) {
        return existsByField("email", email != null ? email.trim().toLowerCase() : null, excludeMaNv, true);
    }

    public List<String> findEmailsByRole(String maVaiTro) {
        return queryMappedList(
                "SELECT DISTINCT nv.email FROM nhan_vien nv " +
                        "JOIN tai_khoan tk ON tk.ma_nv = nv.ma_nv " +
                        "JOIN tai_khoan_vai_tro tkvt ON tkvt.ten_dang_nhap = tk.ten_dang_nhap " +
                        "WHERE tkvt.ma_vai_tro = ? AND tk.trang_thai = 'HOAT_DONG' AND nv.email IS NOT NULL",
                rs -> rs.getString("email"),
                maVaiTro
        );
    }

    private boolean existsByField(String column, String value, String excludeMaNv, boolean caseInsensitive) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String lhs = caseInsensitive ? "LOWER(TRIM(" + column + "))" : "TRIM(" + column + ")";
        String sql = excludeMaNv == null
                ? "SELECT COUNT(*) FROM nhan_vien WHERE " + lhs + " = ?"
                : "SELECT COUNT(*) FROM nhan_vien WHERE " + lhs + " = ? AND ma_nv <> ?";
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, value);
            if (excludeMaNv != null) {
                stmt.setString(2, excludeMaNv);
            }
            rs = stmt.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi kiểm tra trùng lặp nhân viên: " + ex.getMessage(), ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    @Override
    protected NhanVien createEntity(ResultSet rs) throws SQLException {
        return new NhanVien(
                rs.getString("ma_nv"),
                rs.getString("ho_ten"),
                rs.getString("cccd"),
                rs.getString("email"),
                rs.getString("dien_thoai"),
                rs.getString("chuc_vu"),
                rs.getString("ma_phong_ban"),
                rs.getString("trang_thai")
        );
    }
}
