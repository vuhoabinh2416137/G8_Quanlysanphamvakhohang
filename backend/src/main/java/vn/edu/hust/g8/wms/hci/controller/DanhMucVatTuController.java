package vn.edu.hust.g8.wms.hci.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import vn.edu.hust.g8.wms.pd.danhmuc.DanhMuc;
import vn.edu.hust.g8.wms.pd.danhmuc.DanhMucDtos;
import vn.edu.hust.g8.wms.pd.danhmuc.DanhMucVatTuService;
import vn.edu.hust.g8.wms.pd.danhmuc.Kho;
import vn.edu.hust.g8.wms.pd.danhmuc.TonKho;
import vn.edu.hust.g8.wms.pd.danhmuc.VatTu;
import vn.edu.hust.g8.wms.pd.danhmuc.ViTriKho;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class DanhMucVatTuController {

    private final DanhMucVatTuService danhMucVatTuService;

    public DanhMucVatTuController(DanhMucVatTuService danhMucVatTuService) {
        this.danhMucVatTuService = danhMucVatTuService;
    }

    @GetMapping("/categories")
    public ApiResponse<List<DanhMuc>> listCategories() {
        return ApiResponse.ok(danhMucVatTuService.listCategories());
    }

    @PostMapping("/categories")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<DanhMuc> createCategory(@Valid @RequestBody DanhMucDtos.CategoryRequest request) {
        return ApiResponse.ok("Tạo danh mục thành công", danhMucVatTuService.createCategory(request));
    }

    @PutMapping("/categories")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<DanhMuc> updateCategory(@Valid @RequestBody DanhMucDtos.CategoryRequest request) {
        return ApiResponse.ok("Cập nhật danh mục thành công", danhMucVatTuService.updateCategory(null, request));
    }

    @PutMapping("/categories/{maDanhMuc}")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<DanhMuc> updateCategoryById(
            @PathVariable String maDanhMuc,
            @Valid @RequestBody DanhMucDtos.CategoryRequest request
    ) {
        return ApiResponse.ok("Cập nhật danh mục thành công", danhMucVatTuService.updateCategory(maDanhMuc, request));
    }

    @DeleteMapping("/categories/{maDanhMuc}")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<Void> deleteCategory(@PathVariable String maDanhMuc) {
        danhMucVatTuService.deleteCategory(maDanhMuc);
        return ApiResponse.okMessage("Xóa danh mục thành công");
    }

    @GetMapping("/items")
    public ApiResponse<List<VatTu>> listItems(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String maDanhMuc,
            @RequestParam(required = false) String trangThai,
            @RequestParam(required = false) String maKho
    ) {
        return ApiResponse.ok(danhMucVatTuService.listItems(q, maDanhMuc, trangThai, maKho));
    }

    @GetMapping("/items/{maVt}")
    public ApiResponse<DanhMucDtos.ItemDetailResponse> getItem(@PathVariable String maVt) {
        return ApiResponse.ok(danhMucVatTuService.getItem(maVt));
    }

    @PostMapping("/items")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<VatTu> createItem(@Valid @RequestBody DanhMucDtos.ItemRequest request) {
        return ApiResponse.ok("Thêm vật tư thành công", danhMucVatTuService.createItem(request));
    }

    @PutMapping("/items/{maVt}")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<VatTu> updateItem(
            @PathVariable String maVt,
            @Valid @RequestBody DanhMucDtos.ItemRequest request
    ) {
        return ApiResponse.ok("Cập nhật vật tư thành công", danhMucVatTuService.updateItem(maVt, request));
    }

    @PatchMapping("/items/{maVt}/status")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<VatTu> updateItemStatus(
            @PathVariable String maVt,
            @Valid @RequestBody DanhMucDtos.ItemStatusRequest request
    ) {
        return ApiResponse.ok("Cập nhật trạng thái vật tư thành công", danhMucVatTuService.updateItemStatus(maVt, request));
    }

    @GetMapping("/warehouses")
    public ApiResponse<List<Kho>> listWarehouses() {
        return ApiResponse.ok(danhMucVatTuService.listWarehouses());
    }

    @PostMapping("/warehouses/{maKho}/locations")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<ViTriKho> createLocation(
            @PathVariable String maKho,
            @Valid @RequestBody DanhMucDtos.LocationRequest request
    ) {
        return ApiResponse.ok("Thêm vị trí lưu kho thành công", danhMucVatTuService.createLocation(maKho, request));
    }

    @GetMapping("/stocks")
    public ApiResponse<List<TonKho>> listStocks(
            @RequestParam(required = false) String maKho,
            @RequestParam(required = false) String maVt,
            @RequestParam(required = false) Boolean lowOnly
    ) {
        return ApiResponse.ok(danhMucVatTuService.listStocks(maKho, maVt, lowOnly));
    }

    @PutMapping("/stocks/thresholds")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<TonKho> updateThresholds(@Valid @RequestBody DanhMucDtos.ThresholdRequest request) {
        return ApiResponse.ok("Cập nhật định mức tồn kho thành công", danhMucVatTuService.updateThresholds(request));
    }
}
