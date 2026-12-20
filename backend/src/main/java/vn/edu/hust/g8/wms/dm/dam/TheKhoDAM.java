package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.danhmuc.TheKho;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class TheKhoDAM extends AbstractDAM<TheKho, Long> {

    public TheKhoDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<TheKho> getAll() {
        return queryList("SELECT ma_the_kho, ma_kho, ma_vt, loai_giao_dich, so_luong_phat_sinh, ton_sau_giao_dich, ma_chung_tu, thoi_diem FROM the_kho ORDER BY thoi_diem DESC, ma_the_kho DESC");
    }

    @Override
    public Optional<TheKho> getById(Long id) {
        return queryOne("SELECT ma_the_kho, ma_kho, ma_vt, loai_giao_dich, so_luong_phat_sinh, ton_sau_giao_dich, ma_chung_tu, thoi_diem FROM the_kho WHERE ma_the_kho = ?", id);
    }

    public List<TheKho> findByKhoAndVt(String maKho, String maVt) {
        return queryList(
                "SELECT ma_the_kho, ma_kho, ma_vt, loai_giao_dich, so_luong_phat_sinh, ton_sau_giao_dich, ma_chung_tu, thoi_diem " +
                        "FROM the_kho WHERE ma_kho = ? AND ma_vt = ? ORDER BY thoi_diem DESC, ma_the_kho DESC",
                maKho, maVt
        );
    }

    @Override
    public boolean add(TheKho entity) {
        return executeUpdate(
                "INSERT INTO the_kho (ma_kho, ma_vt, loai_giao_dich, so_luong_phat_sinh, ton_sau_giao_dich, ma_chung_tu) VALUES (?, ?, ?, ?, ?, ?)",
                entity.getMaKho(),
                entity.getMaVt(),
                entity.getLoaiGiaoDich(),
                entity.getSoLuongPhatSinh(),
                entity.getTonSauGiaoDich(),
                entity.getMaChungTu()
        ) > 0;
    }

    @Override
    public boolean update(TheKho entity) {
        throw new UnsupportedOperationException("Thẻ kho là sổ cái ghi nối (append-only), không cho phép chỉnh sửa");
    }

    @Override
    public boolean delete(TheKho entity) {
        throw new UnsupportedOperationException("Thẻ kho là sổ cái ghi nối (append-only), không cho phép xóa");
    }

    @Override
    protected TheKho createEntity(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("thoi_diem");
        return new TheKho(
                rs.getLong("ma_the_kho"),
                rs.getString("ma_kho"),
                rs.getString("ma_vt"),
                rs.getString("loai_giao_dich"),
                rs.getInt("so_luong_phat_sinh"),
                rs.getInt("ton_sau_giao_dich"),
                rs.getString("ma_chung_tu"),
                ts != null ? ts.toLocalDateTime() : null
        );
    }
}
