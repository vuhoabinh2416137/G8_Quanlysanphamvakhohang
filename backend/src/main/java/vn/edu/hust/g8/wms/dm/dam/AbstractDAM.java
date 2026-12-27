package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.datasource.DataSourceUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lớp truy xuất dữ liệu cơ sở trừu tượng (Data Access Management - Tầng DM).
 * Sử dụng DataSourceUtils để tham gia đầy đủ vào Spring @Transactional.
 */
public abstract class AbstractDAM<T, ID> {

    protected final DataSource dataSource;

    protected AbstractDAM(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    protected Connection getConnection() {
        return DataSourceUtils.getConnection(dataSource);
    }

    protected void releaseConnection(Connection conn) {
        if (conn != null) {
            DataSourceUtils.releaseConnection(conn, dataSource);
        }
    }

    protected void mutedClose(Connection conn, Statement stmt, ResultSet rs) {
        closeQuietly(stmt, rs);
        releaseConnection(conn);
    }

    protected void closeQuietly(Statement stmt, ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException ignored) {
            }
        }
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException ignored) {
            }
        }
    }

    protected List<T> queryList(String sql, Object... params) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            bindParameters(stmt, params);
            rs = stmt.executeQuery();
            List<T> results = new ArrayList<>();
            while (rs.next()) {
                results.add(createEntity(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw translateSqlException("Lỗi truy vấn danh sách CSDL", ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    protected Optional<T> queryOne(String sql, Object... params) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            bindParameters(stmt, params);
            rs = stmt.executeQuery();
            if (rs.next()) {
                return Optional.of(createEntity(rs));
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw translateSqlException("Lỗi truy vấn bản ghi CSDL", ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    @FunctionalInterface
    protected interface RowMapperFn<R> {
        R map(ResultSet rs) throws SQLException;
    }

    protected <R> List<R> queryMappedList(String sql, RowMapperFn<R> mapper, Object... params) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            bindParameters(stmt, params);
            rs = stmt.executeQuery();
            List<R> results = new ArrayList<>();
            while (rs.next()) {
                results.add(mapper.map(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw translateSqlException("Lỗi truy vấn danh sách CSDL", ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    protected <R> Optional<R> queryMappedOne(String sql, RowMapperFn<R> mapper, Object... params) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            bindParameters(stmt, params);
            rs = stmt.executeQuery();
            if (rs.next()) {
                return Optional.ofNullable(mapper.map(rs));
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw translateSqlException("Lỗi truy vấn bản ghi CSDL", ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    protected int queryInt(String sql, Object... params) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql);
            bindParameters(stmt, params);
            rs = stmt.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw translateSqlException("Lỗi truy vấn số lượng CSDL", ex);
        } finally {
            mutedClose(conn, stmt, rs);
        }
    }

    protected int executeUpdate(String sql, Object... params) {
        Connection conn = getConnection();
        PreparedStatement stmt = null;
        try {
            stmt = conn.prepareStatement(sql);
            bindParameters(stmt, params);
            return stmt.executeUpdate();
        } catch (SQLException ex) {
            throw translateSqlException("Lỗi cập nhật CSDL", ex);
        } finally {
            mutedClose(conn, stmt, null);
        }
    }

    private RuntimeException translateSqlException(String context, SQLException ex) {
        String sqlState = ex.getSQLState();
        if (sqlState != null && sqlState.startsWith("23")) {
            return new DataIntegrityViolationException(context + ": " + ex.getMessage(), ex);
        }
        return new IllegalStateException(context + ": " + ex.getMessage(), ex);
    }

    private void bindParameters(PreparedStatement stmt, Object... params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            stmt.setObject(i + 1, params[i]);
        }
    }

    public abstract List<T> getAll();

    public abstract Optional<T> getById(ID id);

    public abstract boolean add(T entity);

    public abstract boolean update(T entity);

    public abstract boolean delete(T entity);

    protected abstract T createEntity(ResultSet rs) throws SQLException;
}
