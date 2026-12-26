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
import vn.edu.hust.g8.wms.pd.quantri.NhanVien;
import vn.edu.hust.g8.wms.pd.quantri.NhatKyKiemToan;
import vn.edu.hust.g8.wms.pd.quantri.PhongBan;
import vn.edu.hust.g8.wms.pd.quantri.QuanTriService;
import vn.edu.hust.g8.wms.pd.quantri.QuantriDtos;
import vn.edu.hust.g8.wms.pd.quantri.Quyen;
import vn.edu.hust.g8.wms.pd.quantri.VaiTro;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class QuanTriController {

    private final QuanTriService quanTriService;

    public QuanTriController(QuanTriService quanTriService) {
        this.quanTriService = quanTriService;
    }

    @GetMapping("/departments")
    public ApiResponse<List<PhongBan>> listDepartments() {
        return ApiResponse.ok(quanTriService.listDepartments());
    }

    @PostMapping("/departments")
    public ApiResponse<PhongBan> createDepartment(@Valid @RequestBody QuantriDtos.DepartmentRequest request) {
        return ApiResponse.ok("Tạo phòng ban thành công", quanTriService.createDepartment(request));
    }

    @PutMapping("/departments/{maPhongBan}")
    public ApiResponse<PhongBan> updateDepartment(
            @PathVariable String maPhongBan,
            @Valid @RequestBody QuantriDtos.DepartmentRequest request
    ) {
        return ApiResponse.ok("Cập nhật phòng ban thành công", quanTriService.updateDepartment(maPhongBan, request));
    }

    @DeleteMapping("/departments/{maPhongBan}")
    public ApiResponse<Void> deleteDepartment(@PathVariable String maPhongBan) {
        quanTriService.deleteDepartment(maPhongBan);
        return ApiResponse.okMessage("Xóa phòng ban thành công");
    }

    @GetMapping("/employees")
    public ApiResponse<List<NhanVien>> listEmployees() {
        return ApiResponse.ok(quanTriService.listEmployees());
    }

    @PostMapping("/employees")
    public ApiResponse<NhanVien> createEmployee(@Valid @RequestBody QuantriDtos.EmployeeRequest request) {
        return ApiResponse.ok("Thêm nhân viên thành công", quanTriService.createEmployee(request));
    }

    @PutMapping("/employees/{maNv}")
    public ApiResponse<NhanVien> updateEmployee(
            @PathVariable String maNv,
            @Valid @RequestBody QuantriDtos.EmployeeRequest request
    ) {
        return ApiResponse.ok("Cập nhật nhân viên thành công", quanTriService.updateEmployee(maNv, request));
    }

    @GetMapping("/users")
    public ApiResponse<List<QuantriDtos.UserView>> listUsers() {
        return ApiResponse.ok(quanTriService.listUsers());
    }

    @PostMapping("/users")
    public ApiResponse<QuantriDtos.UserView> createUser(@Valid @RequestBody QuantriDtos.CreateUserRequest request) {
        return ApiResponse.ok("Tạo tài khoản thành công", quanTriService.createUser(request));
    }

    @PutMapping("/users/{username}/roles")
    public ApiResponse<QuantriDtos.UserView> updateUserRoles(
            @PathVariable String username,
            @Valid @RequestBody QuantriDtos.UpdateRolesRequest request
    ) {
        return ApiResponse.ok("Cập nhật vai trò thành công", quanTriService.updateUserRoles(username, request));
    }

    @PatchMapping("/users/{username}/status")
    public ApiResponse<QuantriDtos.UserView> updateUserStatus(
            @PathVariable String username,
            @Valid @RequestBody QuantriDtos.UpdateStatusRequest request
    ) {
        return ApiResponse.ok("Cập nhật trạng thái tài khoản thành công", quanTriService.updateUserStatus(username, request));
    }

    @PostMapping("/users/{username}/reset-password")
    public ApiResponse<Void> resetPassword(
            @PathVariable String username,
            @RequestBody(required = false) QuantriDtos.ResetPasswordRequest request
    ) {
        quanTriService.resetPassword(username, request);
        return ApiResponse.okMessage("Đặt lại mật khẩu thành công");
    }

    @GetMapping("/roles")
    public ApiResponse<List<VaiTro>> listRoles() {
        return ApiResponse.ok(quanTriService.listRoles());
    }

    @GetMapping("/permissions")
    public ApiResponse<List<Quyen>> listPermissions() {
        return ApiResponse.ok(quanTriService.listPermissions());
    }

    @PutMapping("/roles/{maVaiTro}/permissions")
    public ApiResponse<VaiTro> updateRolePermissions(
            @PathVariable String maVaiTro,
            @Valid @RequestBody QuantriDtos.UpdateRolePermissionsRequest request
    ) {
        return ApiResponse.ok("Cập nhật quyền vai trò thành công", quanTriService.updateRolePermissions(maVaiTro, request));
    }

    @GetMapping("/audit-logs")
    public ApiResponse<List<NhatKyKiemToan>> listAuditLogs(
            @RequestParam(required = false) String tenDangNhap,
            @RequestParam(required = false) String hanhDong,
            @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(quanTriService.listAuditLogs(tenDangNhap, hanhDong, limit));
    }
}
