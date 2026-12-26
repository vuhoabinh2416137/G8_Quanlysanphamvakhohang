package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.capphat.ChiTietYeuCau;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class ChiTietYeuCauDAM extends AbstractDAM<ChiTietYeuCau, Long> {

    public ChiTietYeuCauDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<ChiTietYeuCau> getAll() {
        return queryList(
                "SELECT ct.id, ct.ma_yeu_cau, ct.ma_vt, vt.ten_vt, vt.don_vi_tinh, ct.so_luong_yeu_cau, ct.so_luong_duyet, ct.ghi_chu " +
                        "FROM chi_tiet_yeu_cau ct JOIN vat_tu vt ON vt.ma_vt = ct.ma_vt ORDER BY ct.id"
        );
    }

    @Override
    public Optional<ChiTietYeuCau> getById(Long id) {
        return queryOne(
                "SELECT ct.id, ct.ma_yeu_cau, ct.ma_vt, vt.ten_vt, vt.don_vi_tinh, ct.so_luong_yeu_cau, ct.so_luong_duyet, ct.ghi_chu " +
                        "FROM chi_tiet_yeu_cau ct JOIN vat_tu vt ON vt.ma_vt = ct.ma_vt WHERE ct.id = ?",
                id
        );
    }

    public List<ChiTietYeuCau> findByMaYeuCau(String maYeuCau) {
        return queryList(
                "SELECT ct.id, ct.ma_yeu_cau, ct.ma_vt, vt.ten_vt, vt.don_vi_tinh, ct.so_luong_yeu_cau, ct.so_luong_duyet, ct.ghi_chu " +
                        "FROM chi_tiet_yeu_cau ct JOIN vat_tu vt ON vt.ma_vt = ct.ma_vt WHERE ct.ma_yeu_cau = ? ORDER BY ct.id",
                maYeuCau
        );
    }

    @Override
    public boolean add(ChiTietYeuCau entity) {
        return executeUpdate(
                "INSERT INTO chi_tiet_yeu_cau (ma_yeu_cau, ma_vt, so_luong_yeu_cau, so_luong_duyet, ghi_chu) VALUES (?, ?, ?, ?, ?)",
                entity.getMaYeuCau(),
                entity.getMaVt(),
                entity.getSoLuongYeuCau(),
                entity.getSoLuongDuyet(),
                entity.getGhiChu()
        ) > 0;
    }

    @Override
    public boolean update(ChiTietYeuCau entity) {
        return executeUpdate(
                "UPDATE chi_tiet_yeu_cau SET so_luong_yeu_cau = ?, so_luong_duyet = ?, ghi_chu = ? WHERE id = ?",
                entity.getSoLuongYeuCau(),
                entity.getSoLuongDuyet(),
                entity.getGhiChu(),
                entity.getId()
        ) > 0;
    }

    public boolean updateApprovedQty(Long id, int soLuongDuyet) {
        return executeUpdate(
                "UPDATE chi_tiet_yeu_cau SET so_luong_duyet = ? WHERE id = ?",
                soLuongDuyet,
                id
        ) > 0;
    }

    @Override
    public boolean delete(ChiTietYeuCau entity) {
        return executeUpdate("DELETE FROM chi_tiet_yeu_cau WHERE id = ?", entity.getId()) > 0;
    }

    public int deleteByMaYeuCau(String maYeuCau) {
        return executeUpdate("DELETE FROM chi_tiet_yeu_cau WHERE ma_yeu_cau = ?", maYeuCau);
    }

    @Override
    protected ChiTietYeuCau createEntity(ResultSet rs) throws SQLException {
        ChiTietYeuCau ct = new ChiTietYeuCau();
        ct.setId(rs.getLong("id"));
        ct.setMaYeuCau(rs.getString("ma_yeu_cau"));
        ct.setMaVt(rs.getString("ma_vt"));
        ct.setSoLuongYeuCau(rs.getInt("so_luong_yeu_cau"));
        ct.setSoLuongDuyet(rs.getInt("so_luong_duyet"));
        ct.setGhiChu(rs.getString("ghi_chu"));
        try {
            ct.setTenVt(rs.getString("ten_vt"));
            ct.setDonViTinh(rs.getString("don_vi_tinh"));
        } catch (SQLException ignored) {
        }
        return ct;
    }
}
