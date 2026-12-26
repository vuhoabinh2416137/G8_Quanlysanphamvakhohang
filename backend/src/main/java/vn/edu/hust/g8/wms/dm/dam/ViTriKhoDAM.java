package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.danhmuc.ViTriKho;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class ViTriKhoDAM extends AbstractDAM<ViTriKho, String> {

    public ViTriKhoDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<ViTriKho> getAll() {
        return queryList("SELECT ma_vi_tri, ma_kho, day_ke, ke, tang, o_ke FROM vi_tri_kho ORDER BY ma_kho, ma_vi_tri");
    }

    @Override
    public Optional<ViTriKho> getById(String id) {
        return queryOne("SELECT ma_vi_tri, ma_kho, day_ke, ke, tang, o_ke FROM vi_tri_kho WHERE ma_vi_tri = ?", id);
    }

    public List<ViTriKho> findByKho(String maKho) {
        return queryList("SELECT ma_vi_tri, ma_kho, day_ke, ke, tang, o_ke FROM vi_tri_kho WHERE ma_kho = ? ORDER BY day_ke, ke, tang, o_ke", maKho);
    }

    @Override
    public boolean add(ViTriKho entity) {
        return executeUpdate(
                "INSERT INTO vi_tri_kho (ma_vi_tri, ma_kho, day_ke, ke, tang, o_ke) VALUES (?, ?, ?, ?, ?, ?)",
                entity.getMaViTri(),
                entity.getMaKho(),
                entity.getDayKe(),
                entity.getKe(),
                entity.getTang(),
                entity.getOKe()
        ) > 0;
    }

    @Override
    public boolean update(ViTriKho entity) {
        return executeUpdate(
                "UPDATE vi_tri_kho SET ma_kho = ?, day_ke = ?, ke = ?, tang = ?, o_ke = ? WHERE ma_vi_tri = ?",
                entity.getMaKho(),
                entity.getDayKe(),
                entity.getKe(),
                entity.getTang(),
                entity.getOKe(),
                entity.getMaViTri()
        ) > 0;
    }

    @Override
    public boolean delete(ViTriKho entity) {
        return executeUpdate("DELETE FROM vi_tri_kho WHERE ma_vi_tri = ?", entity.getMaViTri()) > 0;
    }

    public boolean existsUnique4Cap(String maKho, String dayKe, String ke, String tang, String oKe) {
        return existsUnique4CapExcluding(maKho, dayKe, ke, tang, oKe, null);
    }

    public boolean existsUnique4CapExcluding(String maKho, String dayKe, String ke, String tang, String oKe, String excludeMaViTri) {
        if (excludeMaViTri == null || excludeMaViTri.isBlank()) {
            return queryInt(
                    "SELECT COUNT(*) FROM vi_tri_kho WHERE ma_kho = ? AND day_ke = ? AND ke = ? AND tang = ? AND o_ke = ?",
                    maKho, dayKe, ke, tang, oKe
            ) > 0;
        }
        return queryInt(
                "SELECT COUNT(*) FROM vi_tri_kho WHERE ma_kho = ? AND day_ke = ? AND ke = ? AND tang = ? AND o_ke = ? AND ma_vi_tri <> ?",
                maKho, dayKe, ke, tang, oKe, excludeMaViTri
        ) > 0;
    }

    public boolean isReferenced(String maViTri) {
        return queryInt("SELECT COUNT(*) FROM muc_nhap_kho WHERE ma_vi_tri = ?", maViTri) > 0
                || queryInt("SELECT COUNT(*) FROM muc_xuat_kho WHERE ma_vi_tri = ?", maViTri) > 0;
    }

    @Override
    protected ViTriKho createEntity(ResultSet rs) throws SQLException {
        return new ViTriKho(
                rs.getString("ma_vi_tri"),
                rs.getString("ma_kho"),
                rs.getString("day_ke"),
                rs.getString("ke"),
                rs.getString("tang"),
                rs.getString("o_ke")
        );
    }
}
