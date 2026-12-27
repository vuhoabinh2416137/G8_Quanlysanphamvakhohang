package vn.edu.hust.g8.wms.pd.kiemkebaocao;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.edu.hust.g8.wms.dm.dam.BaoCaoDAM;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.foundation.XlsxExportHelper;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.CanhBaoTonKhoDTO;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.TheKhoDTO;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.ThongKeCapPhatPhongBanDTO;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Service
public class BaoCaoService {

    private final BaoCaoDAM baoCaoDAM;

    public BaoCaoService(BaoCaoDAM baoCaoDAM) {
        this.baoCaoDAM = baoCaoDAM;
    }

    public List<BaoCaoXNT> getXntReport(String maKho, String kyBaoCao) {
        return getXntReport(maKho, kyBaoCao, null, null);
    }

    public List<BaoCaoXNT> getXntReport(String maKho, String kyBaoCao, String tuNgay, String denNgay) {
        LocalDate parsedPeriod = parseKyBaoCao(kyBaoCao);
        LocalDate fromDate = parseDateParam(tuNgay, "tuNgay");
        LocalDate toDate = parseDateParam(denNgay, "denNgay");
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BusinessException(
                    "Ngày bắt đầu (tuNgay) không được lớn hơn ngày kết thúc (denNgay)",
                    HttpStatus.BAD_REQUEST
            );
        }
        if (fromDate != null || toDate != null) {
            return baoCaoDAM.findXntByDateRange(maKho, fromDate, toDate);
        }
        return baoCaoDAM.findXnt(maKho, parsedPeriod);
    }

    public byte[] exportXntCsv(String maKho, String kyBaoCao) {
        return exportXntCsv(maKho, kyBaoCao, null, null);
    }

    public byte[] exportXntCsv(String maKho, String kyBaoCao, String tuNgay, String denNgay) {
        List<BaoCaoXNT> rows = getXntReport(maKho, kyBaoCao, tuNgay, denNgay);
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("Mã kho,Tên kho,Mã vật tư,Tên vật tư,Đơn vị tính,Kỳ báo cáo,Tồn đầu kỳ,Tổng nhập,Tổng xuất,Tồn cuối kỳ\n");
        for (BaoCaoXNT row : rows) {
            sb.append(csvEscape(row.getMaKho())).append(',')
                    .append(csvEscape(row.getTenKho())).append(',')
                    .append(csvEscape(row.getMaVt())).append(',')
                    .append(csvEscape(row.getTenVt())).append(',')
                    .append(csvEscape(row.getDonViTinh())).append(',')
                    .append(csvEscape(row.getKyBaoCao() != null ? row.getKyBaoCao().toString() : "")).append(',')
                    .append(row.getTongTonDau()).append(',')
                    .append(row.getTongNhap()).append(',')
                    .append(row.getTongXuat()).append(',')
                    .append(row.getTongTonCuoi()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportXntXlsx(String maKho, String kyBaoCao) {
        return exportXntXlsx(maKho, kyBaoCao, null, null);
    }

    public byte[] exportXntXlsx(String maKho, String kyBaoCao, String tuNgay, String denNgay) {
        List<BaoCaoXNT> rows = getXntReport(maKho, kyBaoCao, tuNgay, denNgay);
        List<String> headers = List.of(
                "Mã kho", "Tên kho", "Mã vật tư", "Tên vật tư", "Đơn vị tính",
                "Kỳ báo cáo", "Tồn đầu kỳ", "Tổng nhập", "Tổng xuất", "Tồn cuối kỳ"
        );
        List<List<Object>> data = new ArrayList<>();
        for (BaoCaoXNT row : rows) {
            data.add(List.of(
                    nonNull(row.getMaKho()),
                    nonNull(row.getTenKho()),
                    nonNull(row.getMaVt()),
                    nonNull(row.getTenVt()),
                    nonNull(row.getDonViTinh()),
                    row.getKyBaoCao() != null ? row.getKyBaoCao().toString() : "",
                    row.getTongTonDau(),
                    row.getTongNhap(),
                    row.getTongXuat(),
                    row.getTongTonCuoi()
            ));
        }
        return XlsxExportHelper.buildWorkbook("BaoCaoXNT", headers, data);
    }

    public List<TheKhoDTO> getStockCards(String maKho, String maVt) {
        return baoCaoDAM.findStockCards(maKho, maVt);
    }

    public List<CanhBaoTonKhoDTO> getLowStockAlerts(String maKho) {
        return baoCaoDAM.findLowStock(maKho);
    }

    public List<ThongKeCapPhatPhongBanDTO> getAllocationsByDept(String maPhongBan) {
        return baoCaoDAM.findAllocationsByDept(maPhongBan);
    }

    public byte[] exportAllocationsByDeptCsv(String maPhongBan) {
        List<ThongKeCapPhatPhongBanDTO> rows = getAllocationsByDept(maPhongBan);
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("Mã phòng ban,Tên phòng ban,Số yêu cầu,Tổng SL yêu cầu,Tổng SL duyệt,Tổng SL đã xuất\n");
        for (ThongKeCapPhatPhongBanDTO row : rows) {
            sb.append(csvEscape(row.getMaPhongBan())).append(',')
                    .append(csvEscape(row.getTenPhongBan())).append(',')
                    .append(row.getSoYeuCau()).append(',')
                    .append(row.getTongSoLuongYeuCau()).append(',')
                    .append(row.getTongSoLuongDuyet()).append(',')
                    .append(row.getTongSoLuongDaXuat()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportAllocationsByDeptXlsx(String maPhongBan) {
        List<ThongKeCapPhatPhongBanDTO> rows = getAllocationsByDept(maPhongBan);
        List<String> headers = List.of(
                "Mã phòng ban", "Tên phòng ban", "Số yêu cầu",
                "Tổng SL yêu cầu", "Tổng SL duyệt", "Tổng SL đã xuất"
        );
        List<List<Object>> data = new ArrayList<>();
        for (ThongKeCapPhatPhongBanDTO row : rows) {
            data.add(List.of(
                    nonNull(row.getMaPhongBan()),
                    nonNull(row.getTenPhongBan()),
                    row.getSoYeuCau(),
                    row.getTongSoLuongYeuCau(),
                    row.getTongSoLuongDuyet(),
                    row.getTongSoLuongDaXuat()
            ));
        }
        return XlsxExportHelper.buildWorkbook("CapPhatPhongBan", headers, data);
    }

    private String nonNull(String value) {
        return value != null ? value : "";
    }

    private LocalDate parseKyBaoCao(String kyBaoCao) {
        if (kyBaoCao == null || kyBaoCao.isBlank()) {
            return null;
        }
        String trimmed = kyBaoCao.trim();
        try {
            if (trimmed.length() == 7) {
                return YearMonth.parse(trimmed).atDay(1);
            }
            return LocalDate.parse(trimmed).withDayOfMonth(1);
        } catch (Exception ex) {
            throw new BusinessException(
                    "Kỳ báo cáo không hợp lệ (định dạng YYYY-MM hoặc YYYY-MM-DD): " + kyBaoCao,
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private LocalDate parseDateParam(String dateStr, String paramName) {
        if (dateStr == null || dateStr.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(dateStr.trim());
        } catch (Exception ex) {
            throw new BusinessException(
                    "Tham số " + paramName + " không hợp lệ (định dạng YYYY-MM-DD): " + dateStr,
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private String csvEscape(String value) {
        return XlsxExportHelper.escapeCsvCell(value);
    }
}
