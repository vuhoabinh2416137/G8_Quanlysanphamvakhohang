package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.danhmuc.Kho;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class KhoDAM extends AbstractDAM<Kho, String> {

    public KhoDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<Kho> getAll() {
        return queryList("SELECT ma_kho, ten_kho, dia_chi, so_dien_thoai, ma_quan_ly FROM kho ORDER BY ma_kho");
    }

    @Override
    public Optional<Kho> getById(String id) {
        return queryOne("SELECT ma_kho, ten_kho, dia_chi, so_dien_thoai, ma_quan_ly FROM kho WHERE ma_kho = ?", id);
    }

    @Override
    public boolean add(Kho entity) {
        return executeUpdate(
                "INSERT INTO kho (ma_kho, ten_kho, dia_chi, so_dien_thoai, ma_quan_ly) VALUES (?, ?, ?, ?, ?)",
                entity.getMaKho(),
                entity.getTenKho(),
                entity.getDiaChi(),
                entity.getSoDienThoai(),
                entity.getMaQuanLy()
        ) > 0;
    }

    @Override
    public boolean update(Kho entity) {
        return executeUpdate(
                "UPDATE kho SET ten_kho = ?, dia_chi = ?, so_dien_thoai = ?, ma_quan_ly = ? WHERE ma_kho = ?",
                entity.getTenKho(),
                entity.getDiaChi(),
                entity.getSoDienThoai(),
                entity.getMaQuanLy(),
                entity.getMaKho()
        ) > 0;
    }

    @Override
    public boolean delete(Kho entity) {
        return executeUpdate("DELETE FROM kho WHERE ma_kho = ?", entity.getMaKho()) > 0;
    }

    public boolean isReferenced(String maKho) {
        return queryInt("SELECT COUNT(*) FROM ton_kho WHERE ma_kho = ?", maKho) > 0
                || queryInt("SELECT COUNT(*) FROM vi_tri_kho WHERE ma_kho = ?", maKho) > 0
                || queryInt("SELECT COUNT(*) FROM phieu_nhap_kho WHERE ma_kho = ? OR ma_kho_nguon = ?", maKho, maKho) > 0
                || queryInt("SELECT COUNT(*) FROM phieu_xuat_kho WHERE ma_kho = ? OR ma_kho_nhan = ?", maKho, maKho) > 0
                || queryInt("SELECT COUNT(*) FROM phien_kiem_ke WHERE ma_kho = ?", maKho) > 0
                || queryInt("SELECT COUNT(*) FROM yeu_cau_cap_phat WHERE ma_kho_duyet = ?", maKho) > 0
                || queryInt("SELECT COUNT(*) FROM the_kho WHERE ma_kho = ?", maKho) > 0;
    }

    public boolean ping() {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement("SELECT 1");
            rs = stmt.executeQuery();
            return rs.next();
        } catch (SQLException ex) {
            return false;
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    public long countAll() {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement("SELECT COUNT(*) FROM kho");
            rs = stmt.executeQuery();
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi đếm kho: " + ex.getMessage(), ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    @Override
    protected Kho createEntity(ResultSet rs) throws SQLException {
        return new Kho(
                rs.getString("ma_kho"),
                rs.getString("ten_kho"),
                rs.getString("dia_chi"),
                rs.getString("so_dien_thoai"),
                rs.getString("ma_quan_ly")
        );
    }
}
