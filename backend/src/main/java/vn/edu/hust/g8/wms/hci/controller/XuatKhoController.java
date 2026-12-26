package vn.edu.hust.g8.wms.hci.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.g8.wms.foundation.ApiResponse;
import vn.edu.hust.g8.wms.pd.vanhanhkho.PhieuXuatKho;
import vn.edu.hust.g8.wms.pd.vanhanhkho.XuatKhoService;
import vn.edu.hust.g8.wms.pd.vanhanhkho.dto.TaoPhieuXuatRequest;

import java.util.List;

@RestController
@RequestMapping("/api/v1/warehouse/exports")
public class XuatKhoController {

    private final XuatKhoService xuatKhoService;

    public XuatKhoController(XuatKhoService xuatKhoService) {
        this.xuatKhoService = xuatKhoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_STAFF','WAREHOUSE_MGR','DEPT_STAFF')")
    public ResponseEntity<ApiResponse<List<PhieuXuatKho>>> listExports(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String lyDoXuat,
            @RequestParam(required = false) String maYeuCau
    ) {
        return ResponseEntity.ok(ApiResponse.ok(xuatKhoService.listExports(maKho, lyDoXuat, maYeuCau)));
    }

    @GetMapping("/{maPhieuXuat}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_STAFF','WAREHOUSE_MGR','DEPT_STAFF')")
    public ResponseEntity<ApiResponse<PhieuXuatKho>> getExportDetail(@PathVariable String maPhieuXuat) {
        return ResponseEntity.ok(ApiResponse.ok(xuatKhoService.getExportDetail(maPhieuXuat)));
    }

    @PostMapping
    @PreAuthorize("hasRole('WAREHOUSE_STAFF')")
    public ResponseEntity<ApiResponse<PhieuXuatKho>> createExport(@Valid @RequestBody TaoPhieuXuatRequest request) {
        PhieuXuatKho created = xuatKhoService.createExport(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Tạo phiếu xuất kho thành công", created));
    }

    @PostMapping("/{maPhieuXuat}/handover")
    @PreAuthorize("hasAnyRole('WAREHOUSE_STAFF','DEPT_STAFF')")
    public ResponseEntity<ApiResponse<PhieuXuatKho>> confirmHandover(@PathVariable String maPhieuXuat) {
        PhieuXuatKho updated = xuatKhoService.confirmHandover(maPhieuXuat);
        return ResponseEntity.ok(ApiResponse.ok("Xác nhận bàn giao hai bên thành công", updated));
    }

    @PostMapping("/{maPhieuXuat}/cancel")
    @PreAuthorize("hasRole('WAREHOUSE_STAFF')")
    public ResponseEntity<ApiResponse<PhieuXuatKho>> cancelExport(@PathVariable String maPhieuXuat) {
        PhieuXuatKho cancelled = xuatKhoService.cancelExport(maPhieuXuat);
        return ResponseEntity.ok(ApiResponse.ok("Hủy phiếu xuất kho và giải phóng giữ chỗ thành công", cancelled));
    }
}
