package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.danhmuc.CanhBaoTonKho;
import vn.edu.hust.g8.wms.pd.danhmuc.TonKho;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class TonKhoDAM extends AbstractDAM<TonKho, String> {

    public TonKhoDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<TonKho> getAll() {
        return findStocks(null, null, false);
    }

    @Override
    public Optional<TonKho> getById(String compositeKey) {
        if (compositeKey == null || !compositeKey.contains(":")) {
            return Optional.empty();
        }
        String[] parts = compositeKey.split(":", 2);
        return findByKhoAndVt(parts[0], parts[1]);
    }

    public Optional<TonKho> findByKhoAndVt(String maKho, String maVt) {
        return queryOne(
                "SELECT tk.ma_kho, k.ten_kho, tk.ma_vt, vt.ten_vt, vt.don_vi_tinh, " +
                        "tk.so_luong_thuc_te, tk.so_luong_da_giu_cho, tk.nguong_toi_thieu, tk.nguong_toi_da, " +
                        "tk.dang_khoa_kiem_ke, tk.ngay_cap_nhat " +
                        "FROM ton_kho tk " +
                        "JOIN kho k ON k.ma_kho = tk.ma_kho " +
                        "JOIN vat_tu vt ON vt.ma_vt = tk.ma_vt " +
                        "WHERE tk.ma_kho = ? AND tk.ma_vt = ?",
                maKho, maVt
        );
    }

    public Optional<TonKho> findForUpdate(String maKho, String maVt) {
        return queryOne(
                "SELECT ma_kho, ma_vt, so_luong_thuc_te, so_luong_da_giu_cho, nguong_toi_thieu, nguong_toi_da, dang_khoa_kiem_ke, ngay_cap_nhat " +
                        "FROM ton_kho WHERE ma_kho = ? AND ma_vt = ? FOR UPDATE",
                maKho, maVt
        );
    }

    public void lockVatTuForStockInit(String maVt) {
        queryMappedOne(
                "SELECT ma_vt FROM vat_tu WHERE ma_vt = ? FOR UPDATE",
                rs -> rs.getString("ma_vt"),
                maVt
        );
    }

    public List<TonKho> findStocks(String maKho, String maVt, boolean lowOnly) {
        StringBuilder sql = new StringBuilder(
                "SELECT tk.ma_kho, k.ten_kho, tk.ma_vt, vt.ten_vt, vt.don_vi_tinh, " +
                        "tk.so_luong_thuc_te, tk.so_luong_da_giu_cho, tk.nguong_toi_thieu, tk.nguong_toi_da, " +
                        "tk.dang_khoa_kiem_ke, tk.ngay_cap_nhat " +
                        "FROM ton_kho tk " +
                        "JOIN kho k ON k.ma_kho = tk.ma_kho " +
                        "JOIN vat_tu vt ON vt.ma_vt = tk.ma_vt WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        if (maKho != null && !maKho.isBlank()) {
            sql.append(" AND tk.ma_kho = ?");
            params.add(maKho.trim());
        }
        if (maVt != null && !maVt.isBlank()) {
            sql.append(" AND tk.ma_vt = ?");
            params.add(maVt.trim());
        }
        if (lowOnly) {
            sql.append(" AND tk.so_luong_thuc_te <= tk.nguong_toi_thieu");
        }
        sql.append(" ORDER BY tk.ma_kho, tk.ma_vt");
        return queryList(sql.toString(), params.toArray());
    }

    public List<CanhBaoTonKho> findLowStockAlerts() {
        String sql = "SELECT ma_kho, ten_kho, ma_vt, ten_vt, don_vi_tinh, so_luong_thuc_te, so_luong_da_giu_cho, " +
                "so_luong_kha_dung, nguong_toi_thieu, nguong_toi_da, ngay_cap_nhat " +
                "FROM v_canh_bao_ton_kho ORDER BY ma_kho, ma_vt";
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            List<CanhBaoTonKho> alerts = new ArrayList<>();
            while (rs.next()) {
                CanhBaoTonKho item = new CanhBaoTonKho();
                item.setMaKho(rs.getString("ma_kho"));
                item.setTenKho(rs.getString("ten_kho"));
                item.setMaVt(rs.getString("ma_vt"));
                item.setTenVt(rs.getString("ten_vt"));
                item.setDonViTinh(rs.getString("don_vi_tinh"));
                item.setSoLuongThucTe(rs.getInt("so_luong_thuc_te"));
                item.setSoLuongDaGiuCho(rs.getInt("so_luong_da_giu_cho"));
                item.setSoLuongKhaDung(rs.getInt("so_luong_kha_dung"));
                item.setNguongToiThieu(rs.getInt("nguong_toi_thieu"));
                item.setNguongToiDa(rs.getInt("nguong_toi_da"));
                Timestamp ts = rs.getTimestamp("ngay_cap_nhat");
                item.setNgayCapNhat(ts != null ? ts.toLocalDateTime() : null);
                alerts.add(item);
            }
            return alerts;
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi truy vấn cảnh báo tồn kho: " + ex.getMessage(), ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    @Override
    public boolean add(TonKho entity) {
        return executeUpdate(
                "INSERT INTO ton_kho (ma_kho, ma_vt, so_luong_thuc_te, so_luong_da_giu_cho, nguong_toi_thieu, nguong_toi_da, dang_khoa_kiem_ke, ngay_cap_nhat) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)",
                entity.getMaKho(),
                entity.getMaVt(),
                entity.getSoLuongThucTe(),
                entity.getSoLuongDaGiuCho(),
                entity.getNguongToiThieu(),
                entity.getNguongToiDa(),
                entity.isDangKhoaKiemKe()
        ) > 0;
    }

    @Override
    public boolean update(TonKho entity) {
        return executeUpdate(
                "UPDATE ton_kho SET so_luong_thuc_te = ?, so_luong_da_giu_cho = ?, nguong_toi_thieu = ?, nguong_toi_da = ?, " +
                        "dang_khoa_kiem_ke = ?, ngay_cap_nhat = CURRENT_TIMESTAMP WHERE ma_kho = ? AND ma_vt = ?",
                entity.getSoLuongThucTe(),
                entity.getSoLuongDaGiuCho(),
                entity.getNguongToiThieu(),
                entity.getNguongToiDa(),
                entity.isDangKhoaKiemKe(),
                entity.getMaKho(),
                entity.getMaVt()
        ) > 0;
    }

    public boolean updateQuantities(String maKho, String maVt, int soLuongThucTe, int soLuongDaGiuCho) {
        return executeUpdate(
                "UPDATE ton_kho SET so_luong_thuc_te = ?, so_luong_da_giu_cho = ?, ngay_cap_nhat = CURRENT_TIMESTAMP WHERE ma_kho = ? AND ma_vt = ?",
                soLuongThucTe,
                soLuongDaGiuCho,
                maKho,
                maVt
        ) > 0;
    }

    public boolean updateReserved(String maKho, String maVt, int soLuongDaGiuCho) {
        return executeUpdate(
                "UPDATE ton_kho SET so_luong_da_giu_cho = ?, ngay_cap_nhat = CURRENT_TIMESTAMP WHERE ma_kho = ? AND ma_vt = ?",
                soLuongDaGiuCho,
                maKho,
                maVt
        ) > 0;
    }

    public boolean updateThresholds(String maKho, String maVt, int nguongToiThieu, int nguongToiDa) {
        return executeUpdate(
                "UPDATE ton_kho SET nguong_toi_thieu = ?, nguong_toi_da = ?, ngay_cap_nhat = CURRENT_TIMESTAMP WHERE ma_kho = ? AND ma_vt = ?",
                nguongToiThieu,
                nguongToiDa,
                maKho,
                maVt
        ) > 0;
    }

    public void updateKhoaKiemKe(String maKho, boolean locked) {
        executeUpdate(
                "UPDATE ton_kho SET dang_khoa_kiem_ke = ?, ngay_cap_nhat = CURRENT_TIMESTAMP WHERE ma_kho = ?",
                locked,
                maKho
        );
    }

    public int sumTotalStockByVatTu(String maVt) {
        return queryInt("SELECT COALESCE(SUM(so_luong_thuc_te), 0) FROM ton_kho WHERE ma_vt = ?", maVt);
    }

    public boolean isKhoLocked(String maKho) {
        boolean tonKhoLocked = queryInt(
                "SELECT COUNT(*) FROM ton_kho WHERE ma_kho = ? AND dang_khoa_kiem_ke = TRUE",
                maKho
        ) > 0;
        if (tonKhoLocked) {
            return true;
        }
        // Bảo vệ BR27 ngay cả khi kho chưa có bản ghi ton_kho nào
        return queryInt(
                "SELECT COUNT(*) FROM phien_kiem_ke WHERE ma_kho = ? AND trang_thai IN ('DANG_KIEM_DEM', 'CHO_DUYET_KQ')",
                maKho
        ) > 0;
    }

    @Override
    public boolean delete(TonKho entity) {
        return executeUpdate("DELETE FROM ton_kho WHERE ma_kho = ? AND ma_vt = ?", entity.getMaKho(), entity.getMaVt()) > 0;
    }

    @Override
    protected TonKho createEntity(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("ngay_cap_nhat");
        TonKho tk = new TonKho(
                rs.getString("ma_kho"),
                rs.getString("ma_vt"),
                rs.getInt("so_luong_thuc_te"),
                rs.getInt("so_luong_da_giu_cho"),
                rs.getInt("nguong_toi_thieu"),
                rs.getInt("nguong_toi_da"),
                rs.getBoolean("dang_khoa_kiem_ke"),
                ts != null ? ts.toLocalDateTime() : null
        );
        try {
            tk.setTenKho(rs.getString("ten_kho"));
            tk.setTenVt(rs.getString("ten_vt"));
            tk.setDonViTinh(rs.getString("don_vi_tinh"));
        } catch (SQLException ignored) {
        }
        return tk;
    }
}
