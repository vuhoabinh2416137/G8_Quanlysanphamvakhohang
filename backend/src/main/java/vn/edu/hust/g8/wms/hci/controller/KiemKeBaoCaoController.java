package vn.edu.hust.g8.wms.hci.controller;

import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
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

    private final KiemKeService kiemKeService;
    private final BaoCaoService baoCaoService;

    public KiemKeBaoCaoController(KiemKeService kiemKeService, BaoCaoService baoCaoService) {
        this.kiemKeService = kiemKeService;
        this.baoCaoService = baoCaoService;
    }

    @GetMapping("/inventory/audits")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<PhienKiemKe>>> listAudits(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String trangThai
    ) {
        return ResponseEntity.ok(ApiResponse.ok(kiemKeService.listAudits(maKho, trangThai)));
    }

    @GetMapping("/inventory/audits/{maPhien}")
    @PreAuthorize("isAuthenticated()")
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

    @PutMapping("/inventory/audits/{maPhien}/counts")
    @PreAuthorize("hasAnyRole('WAREHOUSE_STAFF','WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> submitCounts(
            @PathVariable String maPhien,
            @Valid @RequestBody CapNhatKiemDemRequest request
    ) {
        PhienKiemKe updated = kiemKeService.submitCounts(maPhien, request);
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật kết quả kiểm đếm thành công", updated));
    }

    @PostMapping("/inventory/audits/{maPhien}/recount")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> requestRecount(@PathVariable String maPhien) {
        PhienKiemKe updated = kiemKeService.requestRecount(maPhien);
        return ResponseEntity.ok(ApiResponse.ok("Đã chuyển phiên kiểm kê về trạng thái kiểm đếm lại", updated));
    }

    @PutMapping("/inventory/audits/{maPhien}/approve")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhienKiemKe>> approveAudit(@PathVariable String maPhien) {
        PhienKiemKe approved = kiemKeService.approveAudit(maPhien);
        return ResponseEntity.ok(ApiResponse.ok("Phê duyệt kiểm kê và cân bằng tồn kho thành công", approved));
    }

    @GetMapping("/reports/xnt")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MGR','ADMIN')")
    public ResponseEntity<ApiResponse<List<BaoCaoXNT>>> getXntReport(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String kyBaoCao
    ) {
        return ResponseEntity.ok(ApiResponse.ok(baoCaoService.getXntReport(maKho, kyBaoCao)));
    }

    @GetMapping("/reports/xnt/export")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MGR','ADMIN')")
    public ResponseEntity<byte[]> exportXntCsv(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String kyBaoCao,
            @RequestParam(defaultValue = "csv") String format
    ) {
        if (!"csv".equalsIgnoreCase(format)) {
            throw new BusinessException("Chỉ hỗ trợ xuất định dạng csv");
        }
        byte[] csvBytes = baoCaoService.exportXntCsv(maKho, kyBaoCao);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename("bao-cao-xnt.csv").build());
        return ResponseEntity.ok().headers(headers).body(csvBytes);
    }

    @GetMapping("/reports/stock-cards")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<TheKhoDTO>>> getStockCards(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String maVt
    ) {
        return ResponseEntity.ok(ApiResponse.ok(baoCaoService.getStockCards(maKho, maVt)));
    }

    @GetMapping("/reports/low-stock")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<CanhBaoTonKhoDTO>>> getLowStockAlerts(
            @RequestParam(required = false) String maKho
    ) {
        return ResponseEntity.ok(ApiResponse.ok(baoCaoService.getLowStockAlerts(maKho)));
    }

    @GetMapping("/reports/allocations-by-dept")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MGR','ADMIN')")
    public ResponseEntity<ApiResponse<List<ThongKeCapPhatPhongBanDTO>>> getAllocationsByDept(
            @RequestParam(required = false) String maPhongBan
    ) {
        return ResponseEntity.ok(ApiResponse.ok(baoCaoService.getAllocationsByDept(maPhongBan)));
    }
}
