package vn.edu.hust.g8.wms.dm.dam;

import org.springframework.stereotype.Repository;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.BaoCaoXNT;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.CanhBaoTonKhoDTO;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.TheKhoDTO;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.ThongKeCapPhatPhongBanDTO;

import javax.sql.DataSource;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class BaoCaoDAM extends AbstractDAM<BaoCaoXNT, String> {

    private static final String SELECT_XNT = """
            SELECT ma_kho, ten_kho, ma_vt, ten_vt, don_vi_tinh, ky_bao_cao,
                   tong_ton_dau, tong_nhap, tong_xuat, tong_ton_cuoi
            FROM v_bao_cao_xnt
            """;

    public BaoCaoDAM(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public List<BaoCaoXNT> getAll() {
        return queryList(SELECT_XNT + " ORDER BY ky_bao_cao DESC, ma_kho ASC, ma_vt ASC");
    }

    public List<BaoCaoXNT> findXnt(String maKho, LocalDate kyBaoCao) {
        StringBuilder sql = new StringBuilder(SELECT_XNT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (maKho != null && !maKho.isBlank()) {
            sql.append(" AND ma_kho = ? ");
            params.add(maKho.trim());
        }
        if (kyBaoCao != null) {
            sql.append(" AND ky_bao_cao = ? ");
            params.add(Date.valueOf(kyBaoCao));
        }
        sql.append(" ORDER BY ky_bao_cao DESC, ma_kho ASC, ma_vt ASC ");
        return queryList(sql.toString(), params.toArray());
    }

    /**
     * Tính báo cáo Xuất - Nhập - Tồn trực tiếp từ sổ cái the_kho trong khoảng ngày [tuNgay, denNgay].
     * Bảo đảm bất biến BR41 / INV-07: tong_ton_cuoi = tong_ton_dau + tong_nhap - tong_xuat,
     * kể cả khi mặt hàng không có phát sinh trong khoảng ngày (kế thừa tồn đầu kỳ).
     */
    public List<BaoCaoXNT> findXntByDateRange(String maKho, LocalDate tuNgay, LocalDate denNgay) {
        Timestamp startTs = tuNgay != null ? Timestamp.valueOf(tuNgay.atStartOfDay()) : null;
        Timestamp endExclTs = denNgay != null ? Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()) : null;
        LocalDate periodLabel = tuNgay != null ? tuNgay : (denNgay != null ? denNgay : LocalDate.now());

        List<Object> params = new ArrayList<>();

        // 1. Tham số cho cột ky_bao_cao
        params.add(Date.valueOf(periodLabel));

        // 2. Biểu thức tính tong_ton_dau: ưu tiên số dư cuối ngay trước startTs,
        //    nếu chưa có thì lấy số dư trước phát sinh đầu tiên trong kỳ (tong_sau - phat_sinh)
        StringBuilder firstInRangeSql = new StringBuilder("""
                SELECT (f.ton_sau_giao_dich - f.so_luong_phat_sinh)
                FROM the_kho f
                WHERE f.ma_kho = c.ma_kho
                  AND f.ma_vt = c.ma_vt
                """);
        if (startTs != null) {
            firstInRangeSql.append(" AND f.thoi_diem >= ? ");
        }
        if (endExclTs != null) {
            firstInRangeSql.append(" AND f.thoi_diem < ? ");
        }
        firstInRangeSql.append(" ORDER BY f.thoi_diem ASC, f.ma_the_kho ASC LIMIT 1 ");

        StringBuilder tonDauExpr = new StringBuilder("COALESCE(");
        if (startTs != null) {
            tonDauExpr.append("""
                    (
                        SELECT prev.ton_sau_giao_dich
                        FROM the_kho prev
                        WHERE prev.ma_kho = c.ma_kho
                          AND prev.ma_vt = c.ma_vt
                          AND prev.thoi_diem < ?
                        ORDER BY prev.thoi_diem DESC, prev.ma_the_kho DESC
                        LIMIT 1
                    ),
                    """);
            params.add(startTs);
        }
        tonDauExpr.append("(").append(firstInRangeSql).append("), 0)");
        if (startTs != null) {
            params.add(startTs);
        }
        if (endExclTs != null) {
            params.add(endExclTs);
        }

        // 3. Biểu thức tính tong_nhap trong [startTs, endExclTs)
        StringBuilder nhapExpr = new StringBuilder("""
                COALESCE((
                    SELECT SUM(t.so_luong_phat_sinh)
                    FROM the_kho t
                    WHERE t.ma_kho = c.ma_kho
                      AND t.ma_vt = c.ma_vt
                      AND t.so_luong_phat_sinh > 0
                """);
        if (startTs != null) {
            nhapExpr.append(" AND t.thoi_diem >= ? ");
            params.add(startTs);
        }
        if (endExclTs != null) {
            nhapExpr.append(" AND t.thoi_diem < ? ");
            params.add(endExclTs);
        }
        nhapExpr.append("), 0)");

        // 4. Biểu thức tính tong_xuat trong [startTs, endExclTs)
        StringBuilder xuatExpr = new StringBuilder("""
                COALESCE((
                    SELECT SUM(-t.so_luong_phat_sinh)
                    FROM the_kho t
                    WHERE t.ma_kho = c.ma_kho
                      AND t.ma_vt = c.ma_vt
                      AND t.so_luong_phat_sinh < 0
                """);
        if (startTs != null) {
            xuatExpr.append(" AND t.thoi_diem >= ? ");
            params.add(startTs);
        }
        if (endExclTs != null) {
            xuatExpr.append(" AND t.thoi_diem < ? ");
            params.add(endExclTs);
        }
        xuatExpr.append("), 0)");

        // 5. Tập (ma_kho, ma_vt) đã xuất hiện trong sổ cái trước endExclTs
        StringBuilder capSubquery = new StringBuilder("""
                SELECT DISTINCT tk.ma_kho, tk.ma_vt
                FROM the_kho tk
                WHERE 1=1
                """);
        if (maKho != null && !maKho.isBlank()) {
            capSubquery.append(" AND tk.ma_kho = ? ");
            params.add(maKho.trim());
        }
        if (endExclTs != null) {
            capSubquery.append(" AND tk.thoi_diem < ? ");
            params.add(endExclTs);
        }

        String sql = "SELECT th.ma_kho, th.ten_kho, th.ma_vt, th.ten_vt, th.don_vi_tinh, "
                + "th.ky_bao_cao, th.tong_ton_dau, th.tong_nhap, th.tong_xuat, "
                + "(th.tong_ton_dau + th.tong_nhap - th.tong_xuat) AS tong_ton_cuoi "
                + "FROM ("
                + "SELECT c.ma_kho, k.ten_kho, c.ma_vt, vt.ten_vt, vt.don_vi_tinh, "
                + "CAST(? AS DATE) AS ky_bao_cao, "
                + tonDauExpr + " AS tong_ton_dau, "
                + nhapExpr + " AS tong_nhap, "
                + xuatExpr + " AS tong_xuat "
                + "FROM (" + capSubquery + ") c "
                + "JOIN kho k ON k.ma_kho = c.ma_kho "
                + "JOIN vat_tu vt ON vt.ma_vt = c.ma_vt"
                + ") th "
                + "ORDER BY th.ma_kho ASC, th.ma_vt ASC";

        return queryList(sql, params.toArray());
    }

    public List<TheKhoDTO> findStockCards(String maKho, String maVt) {
        StringBuilder sql = new StringBuilder("""
                SELECT tk.ma_the_kho, tk.ma_kho, k.ten_kho, tk.ma_vt, vt.ten_vt, vt.don_vi_tinh,
                       tk.loai_giao_dich, tk.so_luong_phat_sinh, tk.ton_sau_giao_dich,
                       tk.ma_chung_tu, tk.thoi_diem
                FROM the_kho tk
                JOIN kho k ON k.ma_kho = tk.ma_kho
                JOIN vat_tu vt ON vt.ma_vt = tk.ma_vt
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (maKho != null && !maKho.isBlank()) {
            sql.append(" AND tk.ma_kho = ? ");
            params.add(maKho.trim());
        }
        if (maVt != null && !maVt.isBlank()) {
            sql.append(" AND tk.ma_vt = ? ");
            params.add(maVt.trim());
        }
        sql.append(" ORDER BY tk.thoi_diem DESC, tk.ma_the_kho DESC ");

        return queryMappedList(sql.toString(), rs -> {
            TheKhoDTO dto = new TheKhoDTO();
            dto.setMaTheKho(rs.getLong("ma_the_kho"));
            dto.setMaKho(rs.getString("ma_kho"));
            dto.setTenKho(rs.getString("ten_kho"));
            dto.setMaVt(rs.getString("ma_vt"));
            dto.setTenVt(rs.getString("ten_vt"));
            dto.setDonViTinh(rs.getString("don_vi_tinh"));
            dto.setLoaiGiaoDich(rs.getString("loai_giao_dich"));
            dto.setSoLuongPhatSinh(rs.getInt("so_luong_phat_sinh"));
            dto.setTonSauGiaoDich(rs.getInt("ton_sau_giao_dich"));
            dto.setMaChungTu(rs.getString("ma_chung_tu"));
            Timestamp ts = rs.getTimestamp("thoi_diem");
            if (ts != null) {
                dto.setThoiDiem(ts.toLocalDateTime());
            }
            return dto;
        }, params.toArray());
    }

    public List<CanhBaoTonKhoDTO> findLowStock(String maKho) {
        StringBuilder sql = new StringBuilder("""
                SELECT ma_kho, ten_kho, ma_vt, ten_vt, don_vi_tinh,
                       so_luong_thuc_te, so_luong_da_giu_cho, so_luong_kha_dung,
                       nguong_toi_thieu, nguong_toi_da, ngay_cap_nhat
                FROM v_canh_bao_ton_kho
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (maKho != null && !maKho.isBlank()) {
            sql.append(" AND ma_kho = ? ");
            params.add(maKho.trim());
        }
        sql.append(" ORDER BY so_luong_kha_dung ASC, ma_kho ASC, ma_vt ASC ");

        return queryMappedList(sql.toString(), rs -> {
            CanhBaoTonKhoDTO dto = new CanhBaoTonKhoDTO();
            dto.setMaKho(rs.getString("ma_kho"));
            dto.setTenKho(rs.getString("ten_kho"));
            dto.setMaVt(rs.getString("ma_vt"));
            dto.setTenVt(rs.getString("ten_vt"));
            dto.setDonViTinh(rs.getString("don_vi_tinh"));
            dto.setSoLuongThucTe(rs.getInt("so_luong_thuc_te"));
            dto.setSoLuongDaGiuCho(rs.getInt("so_luong_da_giu_cho"));
            dto.setSoLuongKhaDung(rs.getInt("so_luong_kha_dung"));
            dto.setNguongToiThieu(rs.getInt("nguong_toi_thieu"));
            dto.setNguongToiDa(rs.getInt("nguong_toi_da"));
            Timestamp ts = rs.getTimestamp("ngay_cap_nhat");
            if (ts != null) {
                dto.setNgayCapNhat(ts.toLocalDateTime());
            }
            return dto;
        }, params.toArray());
    }

    public List<ThongKeCapPhatPhongBanDTO> findAllocationsByDept(String maPhongBan) {
        StringBuilder sql = new StringBuilder("""
                WITH yc_agg AS (
                    SELECT yc.ma_phong_ban,
                           COUNT(DISTINCT yc.ma_yeu_cau) AS so_yeu_cau,
                           COALESCE(SUM(ct.so_luong_yeu_cau), 0) AS tong_yeu_cau,
                           COALESCE(SUM(ct.so_luong_duyet), 0) AS tong_duyet
                    FROM yeu_cau_cap_phat yc
                    LEFT JOIN chi_tiet_yeu_cau ct ON ct.ma_yeu_cau = yc.ma_yeu_cau
                    WHERE yc.trang_thai IN ('DA_DUYET', 'DANG_CAP_PHAT', 'HOAN_THANH')
                    GROUP BY yc.ma_phong_ban
                ),
                xuat_agg AS (
                    SELECT px.ma_phong_ban_nhan AS ma_phong_ban,
                           COALESCE(SUM(mx.so_luong_thuc_xuat), 0) AS tong_da_xuat
                    FROM phieu_xuat_kho px
                    JOIN muc_xuat_kho mx ON mx.ma_phieu_xuat = px.ma_phieu_xuat
                    WHERE px.ly_do_xuat = 'CAP_PHAT_NOI_BO'
                      AND px.trang_thai = 'DA_XAC_NHAN'
                      AND px.ma_phong_ban_nhan IS NOT NULL
                    GROUP BY px.ma_phong_ban_nhan
                )
                SELECT pb.ma_phong_ban, pb.ten_phong_ban,
                       COALESCE(y.so_yeu_cau, 0) AS so_yeu_cau,
                       COALESCE(y.tong_yeu_cau, 0) AS tong_yeu_cau,
                       COALESCE(y.tong_duyet, 0) AS tong_duyet,
                       COALESCE(x.tong_da_xuat, 0) AS tong_da_xuat
                FROM phong_ban pb
                LEFT JOIN yc_agg y ON y.ma_phong_ban = pb.ma_phong_ban
                LEFT JOIN xuat_agg x ON x.ma_phong_ban = pb.ma_phong_ban
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (maPhongBan != null && !maPhongBan.isBlank()) {
            sql.append(" AND pb.ma_phong_ban = ? ");
            params.add(maPhongBan.trim());
        }
        sql.append(" ORDER BY pb.ma_phong_ban ASC ");

        return queryMappedList(sql.toString(), rs -> {
            ThongKeCapPhatPhongBanDTO dto = new ThongKeCapPhatPhongBanDTO();
            dto.setMaPhongBan(rs.getString("ma_phong_ban"));
            dto.setTenPhongBan(rs.getString("ten_phong_ban"));
            dto.setSoYeuCau(rs.getInt("so_yeu_cau"));
            dto.setTongSoLuongYeuCau(rs.getInt("tong_yeu_cau"));
            dto.setTongSoLuongDuyet(rs.getInt("tong_duyet"));
            dto.setTongSoLuongDaXuat(rs.getInt("tong_da_xuat"));
            return dto;
        }, params.toArray());
    }

    @Override
    public Optional<BaoCaoXNT> getById(String id) {
        return Optional.empty();
    }

    @Override
    public boolean add(BaoCaoXNT entity) {
        throw new UnsupportedOperationException("v_bao_cao_xnt là SQL View chỉ đọc");
    }

    @Override
    public boolean update(BaoCaoXNT entity) {
        throw new UnsupportedOperationException("v_bao_cao_xnt là SQL View chỉ đọc");
    }

    @Override
    public boolean delete(BaoCaoXNT entity) {
        throw new UnsupportedOperationException("v_bao_cao_xnt là SQL View chỉ đọc");
    }

    @Override
    protected BaoCaoXNT createEntity(ResultSet rs) throws SQLException {
        BaoCaoXNT row = new BaoCaoXNT();
        row.setMaKho(rs.getString("ma_kho"));
        row.setTenKho(rs.getString("ten_kho"));
        row.setMaVt(rs.getString("ma_vt"));
        row.setTenVt(rs.getString("ten_vt"));
        row.setDonViTinh(rs.getString("don_vi_tinh"));
        Date ky = rs.getDate("ky_bao_cao");
        if (ky != null) {
            row.setKyBaoCao(ky.toLocalDate());
        }
        row.setTongTonDau(rs.getInt("tong_ton_dau"));
        row.setTongNhap(rs.getInt("tong_nhap"));
        row.setTongXuat(rs.getInt("tong_xuat"));
        row.setTongTonCuoi(rs.getInt("tong_ton_cuoi"));
        return row;
    }
}
