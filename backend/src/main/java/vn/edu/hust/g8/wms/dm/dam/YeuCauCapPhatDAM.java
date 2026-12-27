package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.capphat.YeuCauCapPhat;
import vn.edu.hust.g8.wms.pd.common.TrangThaiYeuCau;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class YeuCauCapPhatDAM extends AbstractDAM<YeuCauCapPhat, String> {

    public YeuCauCapPhatDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<YeuCauCapPhat> getAll() {
        return findByFilters(null, null);
    }

    @Override
    public Optional<YeuCauCapPhat> getById(String id) {
        return queryOne(
                "SELECT yc.ma_yeu_cau, yc.ma_phong_ban, pb.ten_phong_ban, yc.ma_nv_yeu_cau, nv.ho_ten AS ten_nv_yeu_cau, " +
                        "yc.ma_kho_duyet, yc.ngay_yeu_cau, yc.ngay_mong_muon_nhan, yc.muc_dich_su_dung, yc.ly_do_tu_choi, yc.trang_thai " +
                        "FROM yeu_cau_cap_phat yc " +
                        "JOIN phong_ban pb ON pb.ma_phong_ban = yc.ma_phong_ban " +
                        "JOIN nhan_vien nv ON nv.ma_nv = yc.ma_nv_yeu_cau " +
                        "WHERE yc.ma_yeu_cau = ?",
                id
        );
    }

    public Optional<YeuCauCapPhat> findForUpdate(String id) {
        return queryOne(
                "SELECT yc.ma_yeu_cau, yc.ma_phong_ban, yc.ma_nv_yeu_cau, yc.ma_kho_duyet, " +
                        "yc.ngay_yeu_cau, yc.ngay_mong_muon_nhan, yc.muc_dich_su_dung, yc.ly_do_tu_choi, yc.trang_thai " +
                        "FROM yeu_cau_cap_phat yc WHERE yc.ma_yeu_cau = ? FOR UPDATE",
                id
        );
    }

    public List<YeuCauCapPhat> findByFilters(String trangThai, String maPhongBan) {
        StringBuilder sql = new StringBuilder(
                "SELECT yc.ma_yeu_cau, yc.ma_phong_ban, pb.ten_phong_ban, yc.ma_nv_yeu_cau, nv.ho_ten AS ten_nv_yeu_cau, " +
                        "yc.ma_kho_duyet, yc.ngay_yeu_cau, yc.ngay_mong_muon_nhan, yc.muc_dich_su_dung, yc.ly_do_tu_choi, yc.trang_thai " +
                        "FROM yeu_cau_cap_phat yc " +
                        "JOIN phong_ban pb ON pb.ma_phong_ban = yc.ma_phong_ban " +
                        "JOIN nhan_vien nv ON nv.ma_nv = yc.ma_nv_yeu_cau WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        if (trangThai != null && !trangThai.isBlank()) {
            sql.append(" AND yc.trang_thai = ?");
            params.add(trangThai.trim());
        }
        if (maPhongBan != null && !maPhongBan.isBlank()) {
            sql.append(" AND yc.ma_phong_ban = ?");
            params.add(maPhongBan.trim());
        }
        sql.append(" ORDER BY yc.ngay_yeu_cau DESC, yc.ma_yeu_cau DESC");
        return queryList(sql.toString(), params.toArray());
    }

    @Override
    public boolean add(YeuCauCapPhat entity) {
        return executeUpdate(
                "INSERT INTO yeu_cau_cap_phat (ma_yeu_cau, ma_phong_ban, ma_nv_yeu_cau, ma_kho_duyet, ngay_mong_muon_nhan, muc_dich_su_dung, ly_do_tu_choi, trang_thai) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                entity.getMaYeuCau(),
                entity.getMaPhongBan(),
                entity.getMaNvYeuCau(),
                entity.getMaKhoDuyet(),
                Date.valueOf(entity.getNgayMongMuonNhan()),
                entity.getMucDichSuDung(),
                entity.getLyDoTuChoi(),
                entity.getTrangThai().name()
        ) > 0;
    }

    @Override
    public boolean update(YeuCauCapPhat entity) {
        return executeUpdate(
                "UPDATE yeu_cau_cap_phat SET ma_phong_ban = ?, ma_kho_duyet = ?, ngay_mong_muon_nhan = ?, muc_dich_su_dung = ?, ly_do_tu_choi = ?, trang_thai = ? WHERE ma_yeu_cau = ?",
                entity.getMaPhongBan(),
                entity.getMaKhoDuyet(),
                Date.valueOf(entity.getNgayMongMuonNhan()),
                entity.getMucDichSuDung(),
                entity.getLyDoTuChoi(),
                entity.getTrangThai().name(),
                entity.getMaYeuCau()
        ) > 0;
    }

    public boolean updateApproval(String maYeuCau, TrangThaiYeuCau trangThai, String maKhoDuyet) {
        return executeUpdate(
                "UPDATE yeu_cau_cap_phat SET trang_thai = ?, ma_kho_duyet = ?, ly_do_tu_choi = NULL WHERE ma_yeu_cau = ?",
                trangThai.name(),
                maKhoDuyet,
                maYeuCau
        ) > 0;
    }

    public int countSubmittedThisMonthByDept(String maPhongBan) {
        return queryInt(
                "SELECT COUNT(*) FROM yeu_cau_cap_phat " +
                        "WHERE ma_phong_ban = ? AND trang_thai IN ('CHO_DUYET','DA_DUYET','DANG_CAP_PHAT','HOAN_THANH') " +
                        "AND ngay_yeu_cau >= ?",
                maPhongBan,
                Timestamp.valueOf(java.time.LocalDate.now().withDayOfMonth(1).atStartOfDay())
        );
    }

    public int sumRequestedQtyThisMonthByDept(String maPhongBan, String excludeMaYeuCau) {
        String base = "SELECT COALESCE(SUM(CASE " +
                "WHEN yc.trang_thai IN ('DA_DUYET','DANG_CAP_PHAT','HOAN_THANH') THEN ct.so_luong_duyet " +
                "ELSE ct.so_luong_yeu_cau END), 0) " +
                "FROM yeu_cau_cap_phat yc " +
                "JOIN chi_tiet_yeu_cau ct ON ct.ma_yeu_cau = yc.ma_yeu_cau " +
                "WHERE yc.ma_phong_ban = ? " +
                "AND yc.trang_thai IN ('CHO_DUYET','DA_DUYET','DANG_CAP_PHAT','HOAN_THANH') " +
                "AND yc.ngay_yeu_cau >= ?";
        Timestamp monthStart = Timestamp.valueOf(java.time.LocalDate.now().withDayOfMonth(1).atStartOfDay());
        if (excludeMaYeuCau != null && !excludeMaYeuCau.isBlank()) {
            return queryInt(base + " AND yc.ma_yeu_cau <> ?", maPhongBan, monthStart, excludeMaYeuCau);
        }
        return queryInt(base, maPhongBan, monthStart);
    }

    public boolean updateStatus(String maYeuCau, TrangThaiYeuCau trangThai, String lyDoTuChoi) {
        return executeUpdate(
                "UPDATE yeu_cau_cap_phat SET trang_thai = ?, ly_do_tu_choi = ? WHERE ma_yeu_cau = ?",
                trangThai.name(),
                lyDoTuChoi,
                maYeuCau
        ) > 0;
    }

    @Override
    public boolean delete(YeuCauCapPhat entity) {
        return executeUpdate("DELETE FROM yeu_cau_cap_phat WHERE ma_yeu_cau = ?", entity.getMaYeuCau()) > 0;
    }

    public long countByTrangThai(TrangThaiYeuCau trangThai) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement("SELECT COUNT(*) FROM yeu_cau_cap_phat WHERE trang_thai = ?");
            stmt.setString(1, trangThai.name());
            rs = stmt.executeQuery();
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi đếm yêu cầu cấp phát: " + ex.getMessage(), ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    @Override
    protected YeuCauCapPhat createEntity(ResultSet rs) throws SQLException {
        YeuCauCapPhat yc = new YeuCauCapPhat();
        yc.setMaYeuCau(rs.getString("ma_yeu_cau"));
        yc.setMaPhongBan(rs.getString("ma_phong_ban"));
        yc.setMaNvYeuCau(rs.getString("ma_nv_yeu_cau"));
        try {
            yc.setMaKhoDuyet(rs.getString("ma_kho_duyet"));
        } catch (SQLException ignored) {
        }
        Timestamp ngayYc = rs.getTimestamp("ngay_yeu_cau");
        yc.setNgayYeuCau(ngayYc != null ? ngayYc.toLocalDateTime() : null);
        Date ngayNhan = rs.getDate("ngay_mong_muon_nhan");
        yc.setNgayMongMuonNhan(ngayNhan != null ? ngayNhan.toLocalDate() : null);
        yc.setMucDichSuDung(rs.getString("muc_dich_su_dung"));
        yc.setLyDoTuChoi(rs.getString("ly_do_tu_choi"));
        yc.setTrangThai(TrangThaiYeuCau.valueOf(rs.getString("trang_thai")));
        try {
            yc.setTenPhongBan(rs.getString("ten_phong_ban"));
            yc.setTenNvYeuCau(rs.getString("ten_nv_yeu_cau"));
        } catch (SQLException ignored) {
        }
        return yc;
    }
}
