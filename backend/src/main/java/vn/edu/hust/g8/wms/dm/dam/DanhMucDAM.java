package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.danhmuc.DanhMuc;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class DanhMucDAM extends AbstractDAM<DanhMuc, String> {

    public DanhMucDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<DanhMuc> getAll() {
        return queryList(
                "SELECT dm.ma_danh_muc, dm.ten_danh_muc, dm.mo_ta, dm.ma_danh_muc_cha, " +
                        "EXISTS (SELECT 1 FROM danh_muc c WHERE c.ma_danh_muc_cha = dm.ma_danh_muc) AS has_children " +
                        "FROM danh_muc dm ORDER BY dm.ma_danh_muc"
        );
    }

    @Override
    public Optional<DanhMuc> getById(String id) {
        return queryOne(
                "SELECT dm.ma_danh_muc, dm.ten_danh_muc, dm.mo_ta, dm.ma_danh_muc_cha, " +
                        "EXISTS (SELECT 1 FROM danh_muc c WHERE c.ma_danh_muc_cha = dm.ma_danh_muc) AS has_children " +
                        "FROM danh_muc dm WHERE dm.ma_danh_muc = ?",
                id
        );
    }

    @Override
    public boolean add(DanhMuc entity) {
        return executeUpdate(
                "INSERT INTO danh_muc (ma_danh_muc, ten_danh_muc, mo_ta, ma_danh_muc_cha) VALUES (?, ?, ?, ?)",
                entity.getMaDanhMuc(),
                entity.getTenDanhMuc(),
                entity.getMoTa(),
                entity.getMaDanhMucCha()
        ) > 0;
    }

    @Override
    public boolean update(DanhMuc entity) {
        return executeUpdate(
                "UPDATE danh_muc SET ten_danh_muc = ?, mo_ta = ?, ma_danh_muc_cha = ? WHERE ma_danh_muc = ?",
                entity.getTenDanhMuc(),
                entity.getMoTa(),
                entity.getMaDanhMucCha(),
                entity.getMaDanhMuc()
        ) > 0;
    }

    @Override
    public boolean delete(DanhMuc entity) {
        return executeUpdate("DELETE FROM danh_muc WHERE ma_danh_muc = ?", entity.getMaDanhMuc()) > 0;
    }

    public boolean hasChildCategories(String maDanhMuc) {
        return countQuery("SELECT COUNT(*) FROM danh_muc WHERE ma_danh_muc_cha = ?", maDanhMuc) > 0;
    }

    public boolean hasItems(String maDanhMuc) {
        return countQuery("SELECT COUNT(*) FROM vat_tu WHERE ma_danh_muc = ?", maDanhMuc) > 0;
    }

    /**
     * BR10: Kiểm tra tên danh mục duy nhất trong cùng cấp (cùng danh mục cha).
     */
    public boolean existsByNameAndParent(String tenDanhMuc, String maDanhMucCha, String excludeMaDanhMuc) {
        if (tenDanhMuc == null || tenDanhMuc.isBlank()) {
            return false;
        }
        String normalizedName = tenDanhMuc.trim().toLowerCase();
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM danh_muc WHERE LOWER(TRIM(ten_danh_muc)) = ?");
        java.util.List<Object> params = new java.util.ArrayList<>();
        params.add(normalizedName);
        if (maDanhMucCha == null || maDanhMucCha.isBlank()) {
            sql.append(" AND ma_danh_muc_cha IS NULL");
        } else {
            sql.append(" AND ma_danh_muc_cha = ?");
            params.add(maDanhMucCha.trim());
        }
        if (excludeMaDanhMuc != null && !excludeMaDanhMuc.isBlank()) {
            sql.append(" AND ma_danh_muc <> ?");
            params.add(excludeMaDanhMuc.trim());
        }
        return queryInt(sql.toString(), params.toArray()) > 0;
    }

    private int countQuery(String sql, String id) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, id);
            rs = stmt.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi kiểm tra danh mục: " + ex.getMessage(), ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    @Override
    protected DanhMuc createEntity(ResultSet rs) throws SQLException {
        DanhMuc dm = new DanhMuc(
                rs.getString("ma_danh_muc"),
                rs.getString("ten_danh_muc"),
                rs.getString("mo_ta"),
                rs.getString("ma_danh_muc_cha")
        );
        try {
            dm.setHasChildren(rs.getBoolean("has_children"));
        } catch (SQLException ignored) {
        }
        return dm;
    }
}
