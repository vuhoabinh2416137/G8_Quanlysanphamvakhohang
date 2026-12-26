package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.quantri.VaiTro;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class VaiTroDAM extends AbstractDAM<VaiTro, String> {

    public VaiTroDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<VaiTro> getAll() {
        return queryList("SELECT ma_vai_tro, ten_vai_tro, mo_ta FROM vai_tro ORDER BY ma_vai_tro");
    }

    @Override
    public Optional<VaiTro> getById(String id) {
        return queryOne("SELECT ma_vai_tro, ten_vai_tro, mo_ta FROM vai_tro WHERE ma_vai_tro = ?", id);
    }

    @Override
    public boolean add(VaiTro entity) {
        return executeUpdate(
                "INSERT INTO vai_tro (ma_vai_tro, ten_vai_tro, mo_ta) VALUES (?, ?, ?)",
                entity.getMaVaiTro(),
                entity.getTenVaiTro(),
                entity.getMoTa()
        ) > 0;
    }

    @Override
    public boolean update(VaiTro entity) {
        return executeUpdate(
                "UPDATE vai_tro SET ten_vai_tro = ?, mo_ta = ? WHERE ma_vai_tro = ?",
                entity.getTenVaiTro(),
                entity.getMoTa(),
                entity.getMaVaiTro()
        ) > 0;
    }

    @Override
    public boolean delete(VaiTro entity) {
        return executeUpdate("DELETE FROM vai_tro WHERE ma_vai_tro = ?", entity.getMaVaiTro()) > 0;
    }

    public void replacePermissions(String maVaiTro, List<String> permissionCodes) {
        executeUpdate("DELETE FROM vai_tro_quyen WHERE ma_vai_tro = ?", maVaiTro);
        if (permissionCodes != null) {
            for (String code : permissionCodes) {
                if (code != null && !code.isBlank()) {
                    executeUpdate(
                            "INSERT INTO vai_tro_quyen (ma_vai_tro, ma_quyen) VALUES (?, ?)",
                            maVaiTro,
                            code.trim()
                    );
                }
            }
        }
    }

    @Override
    protected VaiTro createEntity(ResultSet rs) throws SQLException {
        return new VaiTro(
                rs.getString("ma_vai_tro"),
                rs.getString("ten_vai_tro"),
                rs.getString("mo_ta")
        );
    }
}
