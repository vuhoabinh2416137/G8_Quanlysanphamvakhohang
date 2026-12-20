package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.capphat.LichSuPheDuyet;
import vn.edu.hust.g8.wms.pd.common.LoaiQuyetDinh;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class LichSuPheDuyetDAM extends AbstractDAM<LichSuPheDuyet, Long> {

    public LichSuPheDuyetDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<LichSuPheDuyet> getAll() {
        return queryList(
                "SELECT ls.ma_lich_su, ls.ma_yeu_cau, ls.ma_nv_duyet, nv.ho_ten AS ten_nv_duyet, ls.quyet_dinh, ls.ghi_chu, ls.thoi_diem " +
                        "FROM lich_su_phe_duyet ls JOIN nhan_vien nv ON nv.ma_nv = ls.ma_nv_duyet ORDER BY ls.thoi_diem DESC, ls.ma_lich_su DESC"
        );
    }

    @Override
    public Optional<LichSuPheDuyet> getById(Long id) {
        return queryOne(
                "SELECT ls.ma_lich_su, ls.ma_yeu_cau, ls.ma_nv_duyet, nv.ho_ten AS ten_nv_duyet, ls.quyet_dinh, ls.ghi_chu, ls.thoi_diem " +
                        "FROM lich_su_phe_duyet ls JOIN nhan_vien nv ON nv.ma_nv = ls.ma_nv_duyet WHERE ls.ma_lich_su = ?",
                id
        );
    }

    public List<LichSuPheDuyet> findByMaYeuCau(String maYeuCau) {
        return queryList(
                "SELECT ls.ma_lich_su, ls.ma_yeu_cau, ls.ma_nv_duyet, nv.ho_ten AS ten_nv_duyet, ls.quyet_dinh, ls.ghi_chu, ls.thoi_diem " +
                        "FROM lich_su_phe_duyet ls JOIN nhan_vien nv ON nv.ma_nv = ls.ma_nv_duyet WHERE ls.ma_yeu_cau = ? ORDER BY ls.thoi_diem DESC, ls.ma_lich_su DESC",
                maYeuCau
        );
    }

    @Override
    public boolean add(LichSuPheDuyet entity) {
        return executeUpdate(
                "INSERT INTO lich_su_phe_duyet (ma_yeu_cau, ma_nv_duyet, quyet_dinh, ghi_chu) VALUES (?, ?, ?, ?)",
                entity.getMaYeuCau(),
                entity.getMaNvDuyet(),
                entity.getQuyetDinh().name(),
                entity.getGhiChu()
        ) > 0;
    }

    @Override
    public boolean update(LichSuPheDuyet entity) {
        throw new UnsupportedOperationException("Lịch sử phê duyệt không cho phép chỉnh sửa");
    }

    @Override
    public boolean delete(LichSuPheDuyet entity) {
        throw new UnsupportedOperationException("Lịch sử phê duyệt không cho phép xóa");
    }

    @Override
    protected LichSuPheDuyet createEntity(ResultSet rs) throws SQLException {
        LichSuPheDuyet ls = new LichSuPheDuyet();
        ls.setMaLichSu(rs.getLong("ma_lich_su"));
        ls.setMaYeuCau(rs.getString("ma_yeu_cau"));
        ls.setMaNvDuyet(rs.getString("ma_nv_duyet"));
        ls.setQuyetDinh(LoaiQuyetDinh.valueOf(rs.getString("quyet_dinh")));
        ls.setGhiChu(rs.getString("ghi_chu"));
        Timestamp ts = rs.getTimestamp("thoi_diem");
        ls.setThoiDiem(ts != null ? ts.toLocalDateTime() : null);
        try {
            ls.setTenNvDuyet(rs.getString("ten_nv_duyet"));
        } catch (SQLException ignored) {
        }
        return ls;
    }
}
