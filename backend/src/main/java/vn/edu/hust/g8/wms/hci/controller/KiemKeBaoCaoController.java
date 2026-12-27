package vn.edu.hust.g8.wms.hci.controller;

import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.g8.wms.foundation.ApiResponse;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.BaoCaoService;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.BaoCaoXNT;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.KiemKeService;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.PhienKiemKe;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.CanhBaoTonKhoDTO;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.CapNhatKiemDemRequest;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.TaoPhienKiemKeRequest;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.TheKhoDTO;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.ThongKeCapPhatPhongBanDTO;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class KiemKeBaoCaoController {

    private static final MediaType XLSX_MEDIA_TYPE =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final KiemKeService kiemKeService;
    private final BaoCaoService baoCaoService;

    public KiemKeBaoCaoController(KiemKeService kiemKeService, BaoCaoService baoCaoService) {
        this.kiemKeService = kiemKeService;
        this.baoCaoService = baoCaoService;
    }

    @GetMapping("/inventory/audits")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MGR','WAREHOUSE_STAFF')")
    public ResponseEntity<ApiResponse<List<PhienKiemKe>>> listAudits(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String trangThai
    ) {
        return ResponseEntity.ok(ApiResponse.ok(kiemKeService.listAudits(maKho, trangThai)));
    }

    @GetMapping("/inventory/audits/{maPhien}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MGR','WAREHOUSE_STAFF')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> getAuditDetail(
            @PathVariable String maPhien,
            @RequestParam(defaultValue = "false") boolean blind
    ) {
        return ResponseEntity.ok(ApiResponse.ok(kiemKeService.getAuditDetail(maPhien, blind)));
    }

    @PostMapping("/inventory/audits")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> createAudit(
            @Valid @RequestBody TaoPhienKiemKeRequest request
    ) {
        PhienKiemKe created = kiemKeService.createAudit(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Khởi tạo phiên kiểm kê thành công", created));
    }

    @PostMapping("/inventory/audits/{maPhien}/start")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> startAudit(@PathVariable String maPhien) {
        return ResponseEntity.ok(ApiResponse.ok("Đã bắt đầu kiểm đếm và khóa kho kiểm kê", kiemKeService.startAudit(maPhien)));
    }

    @PutMapping("/inventory/audits/{maPhien}/counts")
    @PreAuthorize("hasAnyRole('WAREHOUSE_STAFF','WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> submitCounts(
            @PathVariable String maPhien,
            @Valid @RequestBody CapNhatKiemDemRequest request
    ) {
        PhienKiemKe updated = kiemKeService.submitCounts(maPhien, request);
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật kết quả kiểm đếm thành công", updated));
    }

    @PatchMapping("/inventory/audits/{maPhien}/explanations")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> updateExplanations(
            @PathVariable String maPhien,
            @Valid @RequestBody CapNhatKiemDemRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật giải trình chênh lệch thành công", kiemKeService.updateExplanations(maPhien, request)));
    }

    @PostMapping("/inventory/audits/{maPhien}/recount")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> requestRecount(@PathVariable String maPhien) {
        PhienKiemKe updated = kiemKeService.requestRecount(maPhien);
        return ResponseEntity.ok(ApiResponse.ok("Đã chuyển phiên kiểm kê về trạng thái kiểm đếm lại", updated));
    }

    @PostMapping("/inventory/audits/{maPhien}/cancel")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> cancelAudit(@PathVariable String maPhien) {
        return ResponseEntity.ok(ApiResponse.ok("Đã hủy phiên kiểm kê và mở khóa kho", kiemKeService.cancelAudit(maPhien)));
    }

    @PutMapping("/inventory/audits/{maPhien}/approve")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> approveAudit(@PathVariable String maPhien) {
        PhienKiemKe approved = kiemKeService.approveAudit(maPhien);
        return ResponseEntity.ok(ApiResponse.ok("Phê duyệt kiểm kê và cân bằng tồn kho thành công", approved));
    }

    @GetMapping("/inventory/audits/{maPhien}/export")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<byte[]> exportAuditReport(
            @PathVariable String maPhien,
            @RequestParam(defaultValue = "xlsx") String format
    ) {
        if ("xlsx".equalsIgnoreCase(format)) {
            byte[] bytes = kiemKeService.exportAuditReport(maPhien, "xlsx");
            return fileResponse(bytes, XLSX_MEDIA_TYPE, "kiem-ke-" + maPhien + ".xlsx");
        }
        if ("csv".equalsIgnoreCase(format)) {
            byte[] bytes = kiemKeService.exportAuditReport(maPhien, "csv");
            return fileResponse(bytes, new MediaType("text", "csv", StandardCharsets.UTF_8), "kiem-ke-" + maPhien + ".csv");
        }
        throw new BusinessException("Chỉ hỗ trợ xuất định dạng csv hoặc xlsx", HttpStatus.BAD_REQUEST);
    }

    @GetMapping("/reports/xnt")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<List<BaoCaoXNT>>> getXntReport(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String kyBaoCao,
            @RequestParam(required = false) String tuNgay,
            @RequestParam(required = false) String denNgay
    ) {
        return ResponseEntity.ok(ApiResponse.ok(baoCaoService.getXntReport(maKho, kyBaoCao, tuNgay, denNgay)));
    }

    @GetMapping("/reports/xnt/export")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<byte[]> exportXnt(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String kyBaoCao,
            @RequestParam(required = false) String tuNgay,
            @RequestParam(required = false) String denNgay,
            @RequestParam(defaultValue = "csv") String format
    ) {
        if ("xlsx".equalsIgnoreCase(format)) {
            byte[] bytes = baoCaoService.exportXntXlsx(maKho, kyBaoCao, tuNgay, denNgay);
            return fileResponse(bytes, XLSX_MEDIA_TYPE, "bao-cao-xnt.xlsx");
        }
        if ("csv".equalsIgnoreCase(format)) {
            byte[] csvBytes = baoCaoService.exportXntCsv(maKho, kyBaoCao, tuNgay, denNgay);
            return fileResponse(csvBytes, new MediaType("text", "csv", StandardCharsets.UTF_8), "bao-cao-xnt.csv");
        }
        throw new BusinessException("Chỉ hỗ trợ xuất định dạng csv hoặc xlsx", HttpStatus.BAD_REQUEST);
    }

    @GetMapping("/reports/stock-cards")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MGR','WAREHOUSE_STAFF')")
    public ResponseEntity<ApiResponse<List<TheKhoDTO>>> getStockCards(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String maVt
    ) {
        return ResponseEntity.ok(ApiResponse.ok(baoCaoService.getStockCards(maKho, maVt)));
    }

    @GetMapping("/reports/low-stock")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MGR','WAREHOUSE_STAFF')")
    public ResponseEntity<ApiResponse<List<CanhBaoTonKhoDTO>>> getLowStockAlerts(
            @RequestParam(required = false) String maKho
    ) {
        return ResponseEntity.ok(ApiResponse.ok(baoCaoService.getLowStockAlerts(maKho)));
    }

    @GetMapping("/reports/allocations-by-dept")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<List<ThongKeCapPhatPhongBanDTO>>> getAllocationsByDept(
            @RequestParam(required = false) String maPhongBan
    ) {
        return ResponseEntity.ok(ApiResponse.ok(baoCaoService.getAllocationsByDept(maPhongBan)));
    }

    @GetMapping("/reports/allocations-by-dept/export")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<byte[]> exportAllocationsByDept(
            @RequestParam(required = false) String maPhongBan,
            @RequestParam(defaultValue = "xlsx") String format
    ) {
        if ("xlsx".equalsIgnoreCase(format)) {
            byte[] bytes = baoCaoService.exportAllocationsByDeptXlsx(maPhongBan);
            return fileResponse(bytes, XLSX_MEDIA_TYPE, "cap-phat-phong-ban.xlsx");
        }
        if ("csv".equalsIgnoreCase(format)) {
            byte[] bytes = baoCaoService.exportAllocationsByDeptCsv(maPhongBan);
            return fileResponse(bytes, new MediaType("text", "csv", StandardCharsets.UTF_8), "cap-phat-phong-ban.csv");
        }
        throw new BusinessException("Chỉ hỗ trợ xuất định dạng csv hoặc xlsx", HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<byte[]> fileResponse(byte[] content, MediaType mediaType, String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        return ResponseEntity.ok().headers(headers).body(content);
    }
}
