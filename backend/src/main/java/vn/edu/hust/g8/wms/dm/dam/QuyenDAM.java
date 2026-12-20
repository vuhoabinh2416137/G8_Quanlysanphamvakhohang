package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.quantri.Quyen;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class QuyenDAM extends AbstractDAM<Quyen, String> {

    public QuyenDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<Quyen> getAll() {
        return queryList("SELECT ma_quyen, ten_quyen, phan_he FROM quyen ORDER BY ma_quyen");
    }

    @Override
    public Optional<Quyen> getById(String id) {
        return queryOne("SELECT ma_quyen, ten_quyen, phan_he FROM quyen WHERE ma_quyen = ?", id);
    }

    public List<Quyen> findByRole(String maVaiTro) {
        return queryList(
                "SELECT q.ma_quyen, q.ten_quyen, q.phan_he FROM quyen q " +
                        "JOIN vai_tro_quyen vtq ON vtq.ma_quyen = q.ma_quyen " +
                        "WHERE vtq.ma_vai_tro = ? ORDER BY q.ma_quyen",
                maVaiTro
        );
    }

    @Override
    public boolean add(Quyen entity) {
        return executeUpdate(
                "INSERT INTO quyen (ma_quyen, ten_quyen, phan_he) VALUES (?, ?, ?)",
                entity.getMaQuyen(),
                entity.getTenQuyen(),
                entity.getPhanHe()
        ) > 0;
    }

    @Override
    public boolean update(Quyen entity) {
        return executeUpdate(
                "UPDATE quyen SET ten_quyen = ?, phan_he = ? WHERE ma_quyen = ?",
                entity.getTenQuyen(),
                entity.getPhanHe(),
                entity.getMaQuyen()
        ) > 0;
    }

    @Override
    public boolean delete(Quyen entity) {
        return executeUpdate("DELETE FROM quyen WHERE ma_quyen = ?", entity.getMaQuyen()) > 0;
    }

    @Override
    protected Quyen createEntity(ResultSet rs) throws SQLException {
        return new Quyen(
                rs.getString("ma_quyen"),
                rs.getString("ten_quyen"),
                rs.getString("phan_he")
        );
    }
}
