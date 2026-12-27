package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.common.TrangThaiTaiKhoan;
import vn.edu.hust.g8.wms.pd.quantri.TaiKhoan;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class TaiKhoanDAM extends AbstractDAM<TaiKhoan, String> {

    public TaiKhoanDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<TaiKhoan> getAll() {
        return queryList("SELECT ten_dang_nhap, mat_khau_hash, ma_nv, so_lan_sai, bat_buoc_doi_mk, trang_thai FROM tai_khoan ORDER BY ten_dang_nhap");
    }

    @Override
    public Optional<TaiKhoan> getById(String username) {
        return queryOne("SELECT ten_dang_nhap, mat_khau_hash, ma_nv, so_lan_sai, bat_buoc_doi_mk, trang_thai FROM tai_khoan WHERE ten_dang_nhap = ?", username);
    }

    @Override
    public boolean add(TaiKhoan entity) {
        return executeUpdate(
                "INSERT INTO tai_khoan (ten_dang_nhap, mat_khau_hash, ma_nv, so_lan_sai, bat_buoc_doi_mk, trang_thai) VALUES (?, ?, ?, ?, ?, ?)",
                entity.getTenDangNhap(),
                entity.getMatKhauHash(),
                entity.getMaNv(),
                entity.getSoLanSai(),
                entity.isBatBuocDoiMk(),
                entity.getTrangThai() != null ? entity.getTrangThai().name() : TrangThaiTaiKhoan.HOAT_DONG.name()
        ) > 0;
    }

    @Override
    public boolean update(TaiKhoan entity) {
        return executeUpdate(
                "UPDATE tai_khoan SET mat_khau_hash = ?, ma_nv = ?, so_lan_sai = ?, bat_buoc_doi_mk = ?, trang_thai = ? WHERE ten_dang_nhap = ?",
                entity.getMatKhauHash(),
                entity.getMaNv(),
                entity.getSoLanSai(),
                entity.isBatBuocDoiMk(),
                entity.getTrangThai() != null ? entity.getTrangThai().name() : TrangThaiTaiKhoan.HOAT_DONG.name(),
                entity.getTenDangNhap()
        ) > 0;
    }

    @Override
    public boolean delete(TaiKhoan entity) {
        return executeUpdate("DELETE FROM tai_khoan WHERE ten_dang_nhap = ?", entity.getTenDangNhap()) > 0;
    }

    public boolean existsByUsername(String tenDangNhap) {
        if (tenDangNhap == null || tenDangNhap.isBlank()) {
            return false;
        }
        return countQuery("SELECT COUNT(*) FROM tai_khoan WHERE ten_dang_nhap = ?", tenDangNhap) > 0;
    }

    public boolean existsByMaNv(String maNv) {
        if (maNv == null || maNv.isBlank()) {
            return false;
        }
        return countQuery("SELECT COUNT(*) FROM tai_khoan WHERE ma_nv = ?", maNv) > 0;
    }

    public int countActiveUsersWithRoleExcluding(String maVaiTro, String excludeUsername) {
        if (excludeUsername == null || excludeUsername.isBlank()) {
            return queryInt(
                    "SELECT COUNT(DISTINCT tk.ten_dang_nhap) FROM tai_khoan tk " +
                            "JOIN tai_khoan_vai_tro tkvt ON tkvt.ten_dang_nhap = tk.ten_dang_nhap " +
                            "WHERE tkvt.ma_vai_tro = ? AND tk.trang_thai = 'HOAT_DONG'",
                    maVaiTro
            );
        }
        return queryInt(
                "SELECT COUNT(DISTINCT tk.ten_dang_nhap) FROM tai_khoan tk " +
                        "JOIN tai_khoan_vai_tro tkvt ON tkvt.ten_dang_nhap = tk.ten_dang_nhap " +
                        "WHERE tkvt.ma_vai_tro = ? AND tk.trang_thai = 'HOAT_DONG' AND tk.ten_dang_nhap <> ?",
                maVaiTro,
                excludeUsername
        );
    }

    public void updateLoginFailure(String tenDangNhap, int soLanSai, TrangThaiTaiKhoan trangThai) {
        executeUpdate(
                "UPDATE tai_khoan SET so_lan_sai = ?, trang_thai = ? WHERE ten_dang_nhap = ?",
                soLanSai,
                trangThai.name(),
                tenDangNhap
        );
    }

    public void resetLoginSuccess(String tenDangNhap) {
        executeUpdate("UPDATE tai_khoan SET so_lan_sai = 0 WHERE ten_dang_nhap = ?", tenDangNhap);
    }

    public void updatePassword(String tenDangNhap, String matKhauHash, boolean batBuocDoiMk) {
        executeUpdate(
                "UPDATE tai_khoan SET mat_khau_hash = ?, bat_buoc_doi_mk = ?, so_lan_sai = 0 WHERE ten_dang_nhap = ?",
                matKhauHash,
                batBuocDoiMk,
                tenDangNhap
        );
    }

    public void updateStatus(String tenDangNhap, TrangThaiTaiKhoan trangThai) {
        if (trangThai == TrangThaiTaiKhoan.HOAT_DONG) {
            executeUpdate(
                    "UPDATE tai_khoan SET trang_thai = ?, so_lan_sai = 0 WHERE ten_dang_nhap = ?",
                    trangThai.name(),
                    tenDangNhap
            );
        } else {
            executeUpdate(
                    "UPDATE tai_khoan SET trang_thai = ? WHERE ten_dang_nhap = ?",
                    trangThai.name(),
                    tenDangNhap
            );
        }
    }

    public List<String> findRolesByUsername(String tenDangNhap) {
        return queryStringList(
                "SELECT ma_vai_tro FROM tai_khoan_vai_tro WHERE ten_dang_nhap = ? ORDER BY ma_vai_tro",
                tenDangNhap
        );
    }

    public List<String> findPermissionsByUsername(String tenDangNhap) {
        return queryStringList(
                "SELECT DISTINCT vtq.ma_quyen FROM tai_khoan_vai_tro tkvt " +
                        "JOIN vai_tro_quyen vtq ON vtq.ma_vai_tro = tkvt.ma_vai_tro " +
                        "WHERE tkvt.ten_dang_nhap = ? ORDER BY vtq.ma_quyen",
                tenDangNhap
        );
    }

    public void replaceRoles(String tenDangNhap, List<String> roles) {
        executeUpdate("DELETE FROM tai_khoan_vai_tro WHERE ten_dang_nhap = ?", tenDangNhap);
        if (roles != null) {
            for (String role : roles) {
                executeUpdate(
                        "INSERT INTO tai_khoan_vai_tro (ten_dang_nhap, ma_vai_tro) VALUES (?, ?)",
                        tenDangNhap,
                        role
                );
            }
        }
    }

    private int countQuery(String sql, String param) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, param);
            rs = stmt.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi đếm bản ghi tài khoản: " + ex.getMessage(), ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    private List<String> queryStringList(String sql, String param) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, param);
            rs = stmt.executeQuery();
            List<String> list = new ArrayList<>();
            while (rs.next()) {
                list.add(rs.getString(1));
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi truy vấn vai trò/quyền: " + ex.getMessage(), ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    @Override
    protected TaiKhoan createEntity(ResultSet rs) throws SQLException {
        return new TaiKhoan(
                rs.getString("ten_dang_nhap"),
                rs.getString("mat_khau_hash"),
                rs.getString("ma_nv"),
                rs.getInt("so_lan_sai"),
                rs.getBoolean("bat_buoc_doi_mk"),
                TrangThaiTaiKhoan.valueOf(rs.getString("trang_thai"))
        );
    }
}
