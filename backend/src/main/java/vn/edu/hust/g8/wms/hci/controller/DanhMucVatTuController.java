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
import vn.edu.hust.g8.wms.pd.quantri.PhongBan;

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

    @GetMapping("/departments")
    public ApiResponse<List<PhongBan>> listLookupDepartments() {
        return ApiResponse.ok(danhMucVatTuService.listLookupDepartments());
    }

    @GetMapping("/warehouses")
    public ApiResponse<List<Kho>> listWarehouses() {
        return ApiResponse.ok(danhMucVatTuService.listWarehouses());
    }

    @PostMapping("/warehouses")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<Kho> createWarehouse(@Valid @RequestBody DanhMucDtos.WarehouseRequest request) {
        return ApiResponse.ok("Thêm kho thành công", danhMucVatTuService.createWarehouse(request));
    }

    @PutMapping("/warehouses/{maKho}")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<Kho> updateWarehouse(
            @PathVariable String maKho,
            @Valid @RequestBody DanhMucDtos.WarehouseRequest request
    ) {
        return ApiResponse.ok("Cập nhật kho thành công", danhMucVatTuService.updateWarehouse(maKho, request));
    }

    @DeleteMapping("/warehouses/{maKho}")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<Void> deleteWarehouse(@PathVariable String maKho) {
        danhMucVatTuService.deleteWarehouse(maKho);
        return ApiResponse.okMessage("Xóa kho thành công");
    }

    @PostMapping("/warehouses/{maKho}/locations")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<ViTriKho> createLocation(
            @PathVariable String maKho,
            @Valid @RequestBody DanhMucDtos.LocationRequest request
    ) {
        return ApiResponse.ok("Thêm vị trí lưu kho thành công", danhMucVatTuService.createLocation(maKho, request));
    }

    @PutMapping("/warehouses/{maKho}/locations/{maViTri}")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<ViTriKho> updateLocation(
            @PathVariable String maKho,
            @PathVariable String maViTri,
            @Valid @RequestBody DanhMucDtos.LocationRequest request
    ) {
        return ApiResponse.ok("Cập nhật vị trí lưu kho thành công", danhMucVatTuService.updateLocation(maKho, maViTri, request));
    }

    @DeleteMapping("/warehouses/{maKho}/locations/{maViTri}")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<Void> deleteLocation(
            @PathVariable String maKho,
            @PathVariable String maViTri
    ) {
        danhMucVatTuService.deleteLocation(maKho, maViTri);
        return ApiResponse.okMessage("Xóa vị trí lưu kho thành công");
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
