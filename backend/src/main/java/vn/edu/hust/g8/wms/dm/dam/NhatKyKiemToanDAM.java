package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.quantri.NhatKyKiemToan;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class NhatKyKiemToanDAM extends AbstractDAM<NhatKyKiemToan, Long> {

    public NhatKyKiemToanDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<NhatKyKiemToan> getAll() {
        return queryList("SELECT ma_log, ma_tham_chieu, ten_dang_nhap, hanh_dong, doi_tuong, dia_chi_ip, thoi_diem FROM nhat_ky_kiem_toan ORDER BY thoi_diem DESC, ma_log DESC");
    }

    @Override
    public Optional<NhatKyKiemToan> getById(Long id) {
        return queryOne("SELECT ma_log, ma_tham_chieu, ten_dang_nhap, hanh_dong, doi_tuong, dia_chi_ip, thoi_diem FROM nhat_ky_kiem_toan WHERE ma_log = ?", id);
    }

    @Override
    public boolean add(NhatKyKiemToan entity) {
        return executeUpdate(
                "INSERT INTO nhat_ky_kiem_toan (ma_tham_chieu, ten_dang_nhap, hanh_dong, doi_tuong, dia_chi_ip) VALUES (?, ?, ?, ?, ?)",
                entity.getMaThamChieu(),
                entity.getTenDangNhap(),
                entity.getHanhDong(),
                entity.getDoiTuong(),
                entity.getDiaChiIp()
        ) > 0;
    }

    @Override
    public boolean update(NhatKyKiemToan entity) {
        throw new UnsupportedOperationException("Nhật ký kiểm toán không cho phép chỉnh sửa");
    }

    @Override
    public boolean delete(NhatKyKiemToan entity) {
        throw new UnsupportedOperationException("Nhật ký kiểm toán không cho phép xóa");
    }

    public List<NhatKyKiemToan> search(String tenDangNhap, String hanhDong, int limit) {
        StringBuilder sql = new StringBuilder("SELECT ma_log, ma_tham_chieu, ten_dang_nhap, hanh_dong, doi_tuong, dia_chi_ip, thoi_diem FROM nhat_ky_kiem_toan WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (tenDangNhap != null && !tenDangNhap.isBlank()) {
            sql.append(" AND ten_dang_nhap = ?");
            params.add(tenDangNhap.trim());
        }
        if (hanhDong != null && !hanhDong.isBlank()) {
            sql.append(" AND hanh_dong = ?");
            params.add(hanhDong.trim());
        }
        int safeLimit = Math.max(1, Math.min(limit, 500));
        sql.append(" ORDER BY thoi_diem DESC, ma_log DESC LIMIT ?");
        params.add(safeLimit);
        return queryList(sql.toString(), params.toArray());
    }

    @Override
    protected NhatKyKiemToan createEntity(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("thoi_diem");
        return new NhatKyKiemToan(
                rs.getLong("ma_log"),
                rs.getString("ma_tham_chieu"),
                rs.getString("ten_dang_nhap"),
                rs.getString("hanh_dong"),
                rs.getString("doi_tuong"),
                rs.getString("dia_chi_ip"),
                ts != null ? ts.toLocalDateTime() : null
        );
    }
}
