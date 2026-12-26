package vn.edu.hust.g8.wms.pd.quantri;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.g8.wms.dm.dam.NhanVienDAM;
import vn.edu.hust.g8.wms.dm.dam.NhatKyKiemToanDAM;
import vn.edu.hust.g8.wms.dm.dam.PhongBanDAM;
import vn.edu.hust.g8.wms.dm.dam.QuyenDAM;
import vn.edu.hust.g8.wms.dm.dam.TaiKhoanDAM;
import vn.edu.hust.g8.wms.dm.dam.VaiTroDAM;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.foundation.ConflictException;
import vn.edu.hust.g8.wms.foundation.ResourceNotFoundException;
import vn.edu.hust.g8.wms.pa.security.SecurityUtils;
import vn.edu.hust.g8.wms.pd.common.TrangThaiTaiKhoan;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class QuanTriService {

    private static final String DEFAULT_TEMP_PASSWORD = "Wms@2026";

    private final PhongBanDAM phongBanDAM;
    private final NhanVienDAM nhanVienDAM;
    private final TaiKhoanDAM taiKhoanDAM;
    private final VaiTroDAM vaiTroDAM;
    private final QuyenDAM quyenDAM;
    private final NhatKyKiemToanDAM nhatKyKiemToanDAM;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogRecorder auditLogRecorder;

    public QuanTriService(
            PhongBanDAM phongBanDAM,
            NhanVienDAM nhanVienDAM,
            TaiKhoanDAM taiKhoanDAM,
            VaiTroDAM vaiTroDAM,
            QuyenDAM quyenDAM,
            NhatKyKiemToanDAM nhatKyKiemToanDAM,
            PasswordEncoder passwordEncoder,
            AuditLogRecorder auditLogRecorder
    ) {
        this.phongBanDAM = phongBanDAM;
        this.nhanVienDAM = nhanVienDAM;
        this.taiKhoanDAM = taiKhoanDAM;
        this.vaiTroDAM = vaiTroDAM;
        this.quyenDAM = quyenDAM;
        this.nhatKyKiemToanDAM = nhatKyKiemToanDAM;
        this.passwordEncoder = passwordEncoder;
        this.auditLogRecorder = auditLogRecorder;
    }

    @Transactional(readOnly = true)
    public List<PhongBan> listDepartments() {
        return phongBanDAM.getAll();
    }

    @Transactional
    public PhongBan createDepartment(QuantriDtos.DepartmentRequest req) {
        if (req.getMaPhongBan() == null || req.getMaPhongBan().isBlank()) {
            throw new BusinessException("Mã phòng ban không được để trống");
        }
        String maPb = req.getMaPhongBan().trim();
        if (phongBanDAM.getById(maPb).isPresent()) {
            throw new ConflictException("Mã phòng ban đã tồn tại: " + maPb + " (BR30)");
        }
        PhongBan pb = new PhongBan(
                maPb,
                req.getTenPhongBan().trim(),
                req.getDienThoai(),
                req.getDiaDiem(),
                req.getHanMucKy() != null ? req.getHanMucKy() : BigDecimal.ZERO,
                req.getTrangThai() != null && !req.getTrangThai().isBlank() ? req.getTrangThai() : "HOAT_DONG"
        );
        phongBanDAM.add(pb);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_DEPARTMENT", "phong_ban:" + maPb, SecurityUtils.getClientIp());
        return phongBanDAM.getById(maPb).orElse(pb);
    }

    @Transactional
    public PhongBan updateDepartment(String maPhongBan, QuantriDtos.DepartmentRequest req) {
        PhongBan existing = phongBanDAM.getById(maPhongBan)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng ban: " + maPhongBan));
        existing.setTenPhongBan(req.getTenPhongBan().trim());
        existing.setDienThoai(req.getDienThoai());
        existing.setDiaDiem(req.getDiaDiem());
        if (req.getHanMucKy() != null) {
            existing.setHanMucKy(req.getHanMucKy());
        }
        if (req.getTrangThai() != null && !req.getTrangThai().isBlank()) {
            existing.setTrangThai(req.getTrangThai());
        }
        phongBanDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_DEPARTMENT", "phong_ban:" + maPhongBan, SecurityUtils.getClientIp());
        return existing;
    }

    @Transactional
    public void deleteDepartment(String maPhongBan) {
        PhongBan existing = phongBanDAM.getById(maPhongBan)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng ban: " + maPhongBan));
        if (phongBanDAM.isReferenced(maPhongBan)) {
            throw new ConflictException("Phòng ban đang được nhân viên hoặc chứng từ tham chiếu, không thể xóa vật lý (BR31)");
        }
        phongBanDAM.delete(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "DELETE_DEPARTMENT", "phong_ban:" + maPhongBan, SecurityUtils.getClientIp());
    }

    @Transactional(readOnly = true)
    public List<NhanVien> listEmployees() {
        return nhanVienDAM.getAll();
    }

    @Transactional
    public NhanVien createEmployee(QuantriDtos.EmployeeRequest req) {
        if (req.getMaNv() == null || req.getMaNv().isBlank()) {
            throw new BusinessException("Mã nhân viên không được để trống");
        }
        String maNv = req.getMaNv().trim();
        if (nhanVienDAM.getById(maNv).isPresent()) {
            throw new ConflictException("Mã nhân viên đã tồn tại: " + maNv);
        }
        validateEmployeeUniqueness(req.getCccd().trim(), req.getEmail().trim(), null);
        validateDepartmentIfPresent(req.getMaPhongBan());

        NhanVien nv = new NhanVien(
                maNv,
                req.getHoTen().trim(),
                req.getCccd().trim(),
                req.getEmail().trim(),
                req.getDienThoai().trim(),
                req.getChucVu(),
                req.getMaPhongBan(),
                req.getTrangThai() != null && !req.getTrangThai().isBlank() ? req.getTrangThai() : "DANG_LAM_VIEC"
        );
        nhanVienDAM.add(nv);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_EMPLOYEE", "nhan_vien:" + maNv, SecurityUtils.getClientIp());
        return nhanVienDAM.getById(maNv).orElse(nv);
    }

    @Transactional
    public NhanVien updateEmployee(String maNv, QuantriDtos.EmployeeRequest req) {
        NhanVien existing = nhanVienDAM.getById(maNv)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên: " + maNv));
        validateEmployeeUniqueness(req.getCccd().trim(), req.getEmail().trim(), maNv);
        validateDepartmentIfPresent(req.getMaPhongBan());

        existing.setHoTen(req.getHoTen().trim());
        existing.setCccd(req.getCccd().trim());
        existing.setEmail(req.getEmail().trim());
        existing.setDienThoai(req.getDienThoai().trim());
        existing.setChucVu(req.getChucVu());
        existing.setMaPhongBan(req.getMaPhongBan());
        if (req.getTrangThai() != null && !req.getTrangThai().isBlank()) {
            existing.setTrangThai(req.getTrangThai());
        }
        nhanVienDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_EMPLOYEE", "nhan_vien:" + maNv, SecurityUtils.getClientIp());
        return existing;
    }

    @Transactional(readOnly = true)
    public List<QuantriDtos.UserView> listUsers() {
        List<TaiKhoan> accounts = taiKhoanDAM.getAll();
        Map<String, NhanVien> empMap = new HashMap<>();
        for (NhanVien nv : nhanVienDAM.getAll()) {
            empMap.put(nv.getMaNv(), nv);
        }
        Map<String, PhongBan> pbMap = new HashMap<>();
        for (PhongBan pb : phongBanDAM.getAll()) {
            pbMap.put(pb.getMaPhongBan(), pb);
        }

        List<QuantriDtos.UserView> views = new ArrayList<>();
        for (TaiKhoan tk : accounts) {
            views.add(toUserView(tk, empMap.get(tk.getMaNv()), pbMap));
        }
        return views;
    }

    @Transactional
    public QuantriDtos.UserView createUser(QuantriDtos.CreateUserRequest req) {
        String username = req.getTenDangNhap().trim();
        if (taiKhoanDAM.existsByUsername(username)) {
            throw new ConflictException("Tên đăng nhập đã tồn tại: " + username);
        }
        NhanVien nv = nhanVienDAM.getById(req.getMaNv().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên: " + req.getMaNv()));
        if (taiKhoanDAM.existsByMaNv(nv.getMaNv())) {
            throw new ConflictException("Nhân viên " + nv.getMaNv() + " đã có tài khoản hệ thống");
        }
        validateRolesExist(req.getRoles());

        String rawPassword = (req.getMatKhau() != null && !req.getMatKhau().isBlank())
                ? req.getMatKhau()
                : DEFAULT_TEMP_PASSWORD;
        TaiKhoan tk = new TaiKhoan(
                username,
                passwordEncoder.encode(rawPassword),
                nv.getMaNv(),
                0,
                true,
                TrangThaiTaiKhoan.HOAT_DONG
        );
        taiKhoanDAM.add(tk);
        taiKhoanDAM.replaceRoles(username, req.getRoles());

        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "CREATE_ACCOUNT_RBAC",
                "tai_khoan:" + username + " (" + nv.getMaNv() + ") -> " + String.join(",", req.getRoles()),
                SecurityUtils.getClientIp()
        );
        return getUserView(username);
    }

    @Transactional
    public QuantriDtos.UserView updateUserRoles(String username, QuantriDtos.UpdateRolesRequest req) {
        taiKhoanDAM.getById(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + username));
        validateRolesExist(req.getRoles());
        taiKhoanDAM.replaceRoles(username, req.getRoles());
        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "UPDATE_USER_ROLES",
                "tai_khoan:" + username + " -> " + String.join(",", req.getRoles()),
                SecurityUtils.getClientIp()
        );
        return getUserView(username);
    }

    @Transactional
    public QuantriDtos.UserView updateUserStatus(String username, QuantriDtos.UpdateStatusRequest req) {
        taiKhoanDAM.getById(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + username));
        TrangThaiTaiKhoan status;
        try {
            status = TrangThaiTaiKhoan.valueOf(req.getTrangThai().trim());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Trạng thái tài khoản không hợp lệ: " + req.getTrangThai());
        }
        taiKhoanDAM.updateStatus(username, status);
        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "UPDATE_USER_STATUS",
                "tai_khoan:" + username + " -> " + status.name(),
                SecurityUtils.getClientIp()
        );
        return getUserView(username);
    }

    @Transactional
    public void resetPassword(String username, QuantriDtos.ResetPasswordRequest req) {
        taiKhoanDAM.getById(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + username));
        String tempPwd = (req != null && req.getMatKhauMoi() != null && !req.getMatKhauMoi().isBlank())
                ? req.getMatKhauMoi()
                : DEFAULT_TEMP_PASSWORD;
        taiKhoanDAM.updatePassword(username, passwordEncoder.encode(tempPwd), true);
        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "RESET_PASSWORD",
                "tai_khoan:" + username,
                SecurityUtils.getClientIp()
        );
    }

    @Transactional(readOnly = true)
    public List<VaiTro> listRoles() {
        List<VaiTro> roles = vaiTroDAM.getAll();
        for (VaiTro role : roles) {
            role.setPermissions(quyenDAM.findByRole(role.getMaVaiTro()));
        }
        return roles;
    }

    @Transactional(readOnly = true)
    public List<Quyen> listPermissions() {
        return quyenDAM.getAll();
    }

    @Transactional
    public VaiTro updateRolePermissions(String maVaiTro, QuantriDtos.UpdateRolePermissionsRequest req) {
        VaiTro role = vaiTroDAM.getById(maVaiTro)
                .orElseThrow(() -> new ResourceNotFoundException("Vai trò không tồn tại: " + maVaiTro));
        List<String> requested = req != null && req.getPermissions() != null ? req.getPermissions() : List.of();
        List<String> normalized = new ArrayList<>();
        for (String permCode : requested) {
            if (permCode == null || permCode.isBlank()) {
                continue;
            }
            String trimmed = permCode.trim();
            if (quyenDAM.getById(trimmed).isEmpty()) {
                throw new ResourceNotFoundException("Quyền không tồn tại: " + trimmed);
            }
            if (!normalized.contains(trimmed)) {
                normalized.add(trimmed);
            }
        }
        vaiTroDAM.replacePermissions(maVaiTro, normalized);
        role.setPermissions(quyenDAM.findByRole(maVaiTro));
        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "UPDATE_ROLE_PERMISSIONS",
                "vai_tro:" + maVaiTro + " -> " + String.join(",", normalized),
                SecurityUtils.getClientIp()
        );
        return role;
    }

    @Transactional(readOnly = true)
    public List<NhatKyKiemToan> listAuditLogs(String tenDangNhap, String hanhDong, Integer limit) {
        int safeLimit = limit != null ? limit : 100;
        return nhatKyKiemToanDAM.search(tenDangNhap, hanhDong, safeLimit);
    }

    private QuantriDtos.UserView getUserView(String username) {
        TaiKhoan tk = taiKhoanDAM.getById(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + username));
        NhanVien nv = nhanVienDAM.getById(tk.getMaNv()).orElse(null);
        Map<String, PhongBan> pbMap = new HashMap<>();
        if (nv != null && nv.getMaPhongBan() != null) {
            phongBanDAM.getById(nv.getMaPhongBan()).ifPresent(pb -> pbMap.put(pb.getMaPhongBan(), pb));
        }
        return toUserView(tk, nv, pbMap);
    }

    private QuantriDtos.UserView toUserView(TaiKhoan tk, NhanVien nv, Map<String, PhongBan> pbMap) {
        QuantriDtos.UserView view = new QuantriDtos.UserView();
        view.setTenDangNhap(tk.getTenDangNhap());
        view.setMaNv(tk.getMaNv());
        view.setSoLanSai(tk.getSoLanSai());
        view.setBatBuocDoiMk(tk.isBatBuocDoiMk());
        view.setTrangThai(tk.getTrangThai().name());
        view.setRoles(taiKhoanDAM.findRolesByUsername(tk.getTenDangNhap()));
        if (nv != null) {
            view.setHoTen(nv.getHoTen());
            view.setEmail(nv.getEmail());
            view.setMaPhongBan(nv.getMaPhongBan());
            if (nv.getMaPhongBan() != null && pbMap.containsKey(nv.getMaPhongBan())) {
                view.setTenPhongBan(pbMap.get(nv.getMaPhongBan()).getTenPhongBan());
            }
        }
        return view;
    }

    private void validateEmployeeUniqueness(String cccd, String email, String excludeMaNv) {
        if (nhanVienDAM.existsByCccd(cccd, excludeMaNv)) {
            throw new ConflictException("Số CCCD đã tồn tại trong hệ thống (BR39)");
        }
        if (nhanVienDAM.existsByEmail(email, excludeMaNv)) {
            throw new ConflictException("Email đã tồn tại trong hệ thống (BR39)");
        }
    }

    private void validateDepartmentIfPresent(String maPhongBan) {
        if (maPhongBan != null && !maPhongBan.isBlank() && phongBanDAM.getById(maPhongBan).isEmpty()) {
            throw new ResourceNotFoundException("Không tìm thấy phòng ban: " + maPhongBan);
        }
    }

    private void validateRolesExist(List<String> roles) {
        if (roles == null || roles.isEmpty()) {
            throw new BusinessException("Danh sách vai trò không được rỗng");
        }
        for (String role : roles) {
            if (vaiTroDAM.getById(role).isEmpty()) {
                throw new ResourceNotFoundException("Vai trò không tồn tại: " + role);
            }
        }
    }
}
