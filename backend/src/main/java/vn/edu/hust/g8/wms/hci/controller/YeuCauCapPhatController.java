package vn.edu.hust.g8.wms.hci.controller;

import jakarta.validation.Valid;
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
import vn.edu.hust.g8.wms.pd.capphat.CapPhatDtos;
import vn.edu.hust.g8.wms.pd.capphat.YeuCauCapPhat;
import vn.edu.hust.g8.wms.pd.capphat.YeuCauCapPhatService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/allocations")
public class YeuCauCapPhatController {

    private final YeuCauCapPhatService yeuCauCapPhatService;

    public YeuCauCapPhatController(YeuCauCapPhatService yeuCauCapPhatService) {
        this.yeuCauCapPhatService = yeuCauCapPhatService;
    }

    @GetMapping("/requests")
    @PreAuthorize("hasAnyRole('DEPT_STAFF','WAREHOUSE_MGR','WAREHOUSE_STAFF')")
    public ApiResponse<List<YeuCauCapPhat>> listRequests(
            @RequestParam(required = false) String trangThai,
            @RequestParam(required = false) String maPhongBan
    ) {
        return ApiResponse.ok(yeuCauCapPhatService.listRequests(trangThai, maPhongBan));
    }

    @GetMapping("/requests/{maYeuCau}")
    @PreAuthorize("hasAnyRole('DEPT_STAFF','WAREHOUSE_MGR','WAREHOUSE_STAFF')")
    public ApiResponse<YeuCauCapPhat> getRequest(
            @PathVariable String maYeuCau,
            @RequestParam(required = false) String maKho
    ) {
        return ApiResponse.ok(yeuCauCapPhatService.getRequestDetail(maYeuCau, maKho));
    }

    @PostMapping("/requests")
    @PreAuthorize("hasRole('DEPT_STAFF')")
    public ApiResponse<YeuCauCapPhat> createRequest(@Valid @RequestBody CapPhatDtos.CreateRequestBody request) {
        return ApiResponse.ok("Lập yêu cầu cấp phát thành công", yeuCauCapPhatService.createRequest(request));
    }

    @PutMapping("/requests/{maYeuCau}")
    @PreAuthorize("hasRole('DEPT_STAFF')")
    public ApiResponse<YeuCauCapPhat> updateRequest(
            @PathVariable String maYeuCau,
            @Valid @RequestBody CapPhatDtos.CreateRequestBody request
    ) {
        return ApiResponse.ok("Cập nhật yêu cầu nháp thành công", yeuCauCapPhatService.updateRequest(maYeuCau, request));
    }

    @PostMapping("/requests/{maYeuCau}/submit")
    @PreAuthorize("hasRole('DEPT_STAFF')")
    public ApiResponse<YeuCauCapPhat> submitRequest(@PathVariable String maYeuCau) {
        return ApiResponse.ok("Gửi duyệt yêu cầu thành công", yeuCauCapPhatService.submitRequest(maYeuCau));
    }

    @PostMapping("/requests/{maYeuCau}/cancel")
    @PreAuthorize("hasRole('DEPT_STAFF')")
    public ApiResponse<YeuCauCapPhat> cancelRequest(@PathVariable String maYeuCau) {
        return ApiResponse.ok("Hủy yêu cầu thành công", yeuCauCapPhatService.cancelRequest(maYeuCau));
    }

    @GetMapping("/approvals/pending")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<List<YeuCauCapPhat>> listPendingApprovals(
            @RequestParam(required = false) String maKho
    ) {
        return ApiResponse.ok(yeuCauCapPhatService.listPendingApprovals(maKho));
    }

    @PutMapping("/requests/{maYeuCau}/decision")
    @PreAuthorize("hasRole('WAREHOUSE_MGR')")
    public ApiResponse<YeuCauCapPhat> decideRequest(
            @PathVariable String maYeuCau,
            @Valid @RequestBody CapPhatDtos.DecisionBody body
    ) {
        return ApiResponse.ok("Thẩm định yêu cầu cấp phát thành công", yeuCauCapPhatService.decideRequest(maYeuCau, body));
    }
}
