package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.common.TrangThaiVT;
import vn.edu.hust.g8.wms.pd.danhmuc.VatTu;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class VatTuDAM extends AbstractDAM<VatTu, String> {

    public VatTuDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<VatTu> getAll() {
        return queryList(
                "SELECT vt.ma_vt, vt.ten_vt, vt.don_vi_tinh, vt.quy_cach, vt.hinh_anh_url, vt.ma_danh_muc, dm.ten_danh_muc, vt.trang_thai " +
                        "FROM vat_tu vt LEFT JOIN danh_muc dm ON dm.ma_danh_muc = vt.ma_danh_muc ORDER BY vt.ma_vt"
        );
    }

    @Override
    public Optional<VatTu> getById(String id) {
        return queryOne(
                "SELECT vt.ma_vt, vt.ten_vt, vt.don_vi_tinh, vt.quy_cach, vt.hinh_anh_url, vt.ma_danh_muc, dm.ten_danh_muc, vt.trang_thai " +
                        "FROM vat_tu vt LEFT JOIN danh_muc dm ON dm.ma_danh_muc = vt.ma_danh_muc WHERE vt.ma_vt = ?",
                id
        );
    }

    public List<VatTu> search(String q, String maDanhMuc, String trangThai, String maKho) {
        StringBuilder sql = new StringBuilder(
                "SELECT DISTINCT vt.ma_vt, vt.ten_vt, vt.don_vi_tinh, vt.quy_cach, vt.hinh_anh_url, vt.ma_danh_muc, dm.ten_danh_muc, vt.trang_thai " +
                        "FROM vat_tu vt LEFT JOIN danh_muc dm ON dm.ma_danh_muc = vt.ma_danh_muc "
        );
        List<Object> params = new ArrayList<>();
        if (maKho != null && !maKho.isBlank()) {
            sql.append("JOIN ton_kho tk ON tk.ma_vt = vt.ma_vt AND tk.ma_kho = ? ");
            params.add(maKho.trim());
        }
        sql.append("WHERE 1=1");
        if (q != null && !q.isBlank()) {
            String escaped = q.trim().toLowerCase()
                    .replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
            String pattern = "%" + escaped + "%";
            sql.append(" AND (LOWER(vt.ma_vt) LIKE ? ESCAPE '\\' OR LOWER(vt.ten_vt) LIKE ? ESCAPE '\\')");
            params.add(pattern);
            params.add(pattern);
        }
        if (maDanhMuc != null && !maDanhMuc.isBlank()) {
            sql.append(" AND vt.ma_danh_muc = ?");
            params.add(maDanhMuc.trim());
        }
        if (trangThai != null && !trangThai.isBlank()) {
            sql.append(" AND vt.trang_thai = ?");
            params.add(trangThai.trim());
        }
        sql.append(" ORDER BY vt.ma_vt");
        return queryList(sql.toString(), params.toArray());
    }

    @Override
    public boolean add(VatTu entity) {
        return executeUpdate(
                "INSERT INTO vat_tu (ma_vt, ten_vt, don_vi_tinh, quy_cach, hinh_anh_url, ma_danh_muc, trang_thai) VALUES (?, ?, ?, ?, ?, ?, ?)",
                entity.getMaVt(),
                entity.getTenVt(),
                entity.getDonViTinh(),
                entity.getQuyCach(),
                entity.getHinhAnhUrl(),
                entity.getMaDanhMuc(),
                entity.getTrangThai() != null ? entity.getTrangThai().name() : TrangThaiVT.DANG_SU_DUNG.name()
        ) > 0;
    }

    @Override
    public boolean update(VatTu entity) {
        return executeUpdate(
                "UPDATE vat_tu SET ten_vt = ?, don_vi_tinh = ?, quy_cach = ?, hinh_anh_url = ?, ma_danh_muc = ?, trang_thai = ? WHERE ma_vt = ?",
                entity.getTenVt(),
                entity.getDonViTinh(),
                entity.getQuyCach(),
                entity.getHinhAnhUrl(),
                entity.getMaDanhMuc(),
                entity.getTrangThai() != null ? entity.getTrangThai().name() : TrangThaiVT.DANG_SU_DUNG.name(),
                entity.getMaVt()
        ) > 0;
    }

    public boolean updateStatus(String maVt, TrangThaiVT trangThai) {
        return executeUpdate("UPDATE vat_tu SET trang_thai = ? WHERE ma_vt = ?", trangThai.name(), maVt) > 0;
    }

    @Override
    public boolean delete(VatTu entity) {
        return executeUpdate("DELETE FROM vat_tu WHERE ma_vt = ?", entity.getMaVt()) > 0;
    }

    public long countAll() {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement("SELECT COUNT(*) FROM vat_tu");
            rs = stmt.executeQuery();
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi đếm vật tư: " + ex.getMessage(), ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    @Override
    protected VatTu createEntity(ResultSet rs) throws SQLException {
        VatTu vt = new VatTu(
                rs.getString("ma_vt"),
                rs.getString("ten_vt"),
                rs.getString("don_vi_tinh"),
                rs.getString("quy_cach"),
                rs.getString("hinh_anh_url"),
                rs.getString("ma_danh_muc"),
                TrangThaiVT.valueOf(rs.getString("trang_thai"))
        );
        try {
            vt.setTenDanhMuc(rs.getString("ten_danh_muc"));
        } catch (SQLException ignored) {
        }
        return vt;
    }
}
