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
import vn.edu.hust.g8.wms.pd.vanhanhkho.NhapKhoService;
import vn.edu.hust.g8.wms.pd.vanhanhkho.PhieuNhapKho;
import vn.edu.hust.g8.wms.pd.vanhanhkho.dto.TaoPhieuNhapRequest;

import java.util.List;

@RestController
@RequestMapping("/api/v1/warehouse/imports")
public class NhapKhoController {

    private final NhapKhoService nhapKhoService;

    public NhapKhoController(NhapKhoService nhapKhoService) {
        this.nhapKhoService = nhapKhoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_STAFF','WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<List<PhieuNhapKho>>> listImports(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String lyDoNhap
    ) {
        return ResponseEntity.ok(ApiResponse.ok(nhapKhoService.listImports(maKho, lyDoNhap)));
    }

    @GetMapping("/{maPhieuNhap}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_STAFF','WAREHOUSE_MGR')")
    public ResponseEntity<ApiResponse<PhieuNhapKho>> getImportDetail(@PathVariable String maPhieuNhap) {
        return ResponseEntity.ok(ApiResponse.ok(nhapKhoService.getImportDetail(maPhieuNhap)));
    }

    @PostMapping
    @PreAuthorize("hasRole('WAREHOUSE_STAFF')")
    public ResponseEntity<ApiResponse<PhieuNhapKho>> createImport(@Valid @RequestBody TaoPhieuNhapRequest request) {
        PhieuNhapKho created = nhapKhoService.createImport(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Tạo phiếu nhập kho thành công", created));
    }
}
