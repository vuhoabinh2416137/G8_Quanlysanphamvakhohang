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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class QuanTriService {

    private static final String DEFAULT_TEMP_PASSWORD = "Wms@2026";
    private static final String ROLE_ADMIN = "ROLE_ADMIN";
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final Set<String> ALLOWED_DEPT_STATUSES = Set.of("HOAT_DONG", "NGUNG_HOAT_DONG");
    private static final Set<String> ALLOWED_EMP_STATUSES = Set.of("DANG_LAM_VIEC", "TAM_NGHI", "NGHI_VIEC");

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
        String maPb = normalizeBlank(req.getMaPhongBan());
        if (maPb == null) {
            throw new BusinessException("Mã phòng ban không được để trống");
        }
        if (phongBanDAM.getById(maPb).isPresent()) {
            throw new ConflictException("Mã phòng ban đã tồn tại: " + maPb + " (BR30)");
        }
        String trangThai = validateAllowedStatus(req.getTrangThai(), ALLOWED_DEPT_STATUSES, "Trạng thái phòng ban", "HOAT_DONG");
        PhongBan pb = new PhongBan(
                maPb,
                req.getTenPhongBan().trim(),
                normalizeBlank(req.getDienThoai()),
                normalizeBlank(req.getDiaDiem()),
                req.getHanMucKy() != null ? req.getHanMucKy() : BigDecimal.ZERO,
                trangThai
        );
        phongBanDAM.add(pb);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_DEPARTMENT", "phong_ban:" + maPb, SecurityUtils.getClientIp());
        return phongBanDAM.getById(maPb).orElse(pb);
    }

    @Transactional
    public PhongBan updateDepartment(String maPhongBan, QuantriDtos.DepartmentRequest req) {
        String maPb = requireNonBlank(maPhongBan, "Mã phòng ban không được để trống");
        PhongBan existing = phongBanDAM.getById(maPb)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng ban: " + maPb));
        existing.setTenPhongBan(req.getTenPhongBan().trim());
        existing.setDienThoai(normalizeBlank(req.getDienThoai()));
        existing.setDiaDiem(normalizeBlank(req.getDiaDiem()));
        if (req.getHanMucKy() != null) {
            existing.setHanMucKy(req.getHanMucKy());
        }
        if (req.getTrangThai() != null && !req.getTrangThai().isBlank()) {
            existing.setTrangThai(validateAllowedStatus(req.getTrangThai(), ALLOWED_DEPT_STATUSES, "Trạng thái phòng ban", existing.getTrangThai()));
        }
        phongBanDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_DEPARTMENT", "phong_ban:" + maPb, SecurityUtils.getClientIp());
        return existing;
    }

    @Transactional
    public void deleteDepartment(String maPhongBan) {
        String maPb = requireNonBlank(maPhongBan, "Mã phòng ban không được để trống");
        PhongBan existing = phongBanDAM.getById(maPb)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng ban: " + maPb));
        if (phongBanDAM.isReferenced(maPb)) {
            throw new ConflictException("Phòng ban đang được nhân viên hoặc chứng từ tham chiếu, không thể xóa vật lý (BR31)");
        }
        phongBanDAM.delete(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "DELETE_DEPARTMENT", "phong_ban:" + maPb, SecurityUtils.getClientIp());
    }

    @Transactional(readOnly = true)
    public List<NhanVien> listEmployees() {
        return nhanVienDAM.getAll();
    }

    @Transactional
    public NhanVien createEmployee(QuantriDtos.EmployeeRequest req) {
        String maNv = normalizeBlank(req.getMaNv());
        if (maNv == null) {
            throw new BusinessException("Mã nhân viên không được để trống");
        }
        if (nhanVienDAM.getById(maNv).isPresent()) {
            throw new ConflictException("Mã nhân viên đã tồn tại: " + maNv);
        }
        String cccd = req.getCccd().trim();
        String email = req.getEmail().trim();
        String maPhongBan = normalizeBlank(req.getMaPhongBan());
        validateEmployeeUniqueness(cccd, email, null);
        validateDepartmentIfPresent(maPhongBan);
        String trangThai = validateAllowedStatus(req.getTrangThai(), ALLOWED_EMP_STATUSES, "Trạng thái nhân viên", "DANG_LAM_VIEC");

        NhanVien nv = new NhanVien(
                maNv,
                req.getHoTen().trim(),
                cccd,
                email,
                req.getDienThoai().trim(),
                normalizeBlank(req.getChucVu()),
                maPhongBan,
                trangThai
        );
        nhanVienDAM.add(nv);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_EMPLOYEE", "nhan_vien:" + maNv, SecurityUtils.getClientIp());
        return nhanVienDAM.getById(maNv).orElse(nv);
    }

    @Transactional
    public NhanVien updateEmployee(String maNv, QuantriDtos.EmployeeRequest req) {
        String empId = requireNonBlank(maNv, "Mã nhân viên không được để trống");
        NhanVien existing = nhanVienDAM.getById(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên: " + empId));
        String cccd = req.getCccd().trim();
        String email = req.getEmail().trim();
        String maPhongBan = normalizeBlank(req.getMaPhongBan());
        validateEmployeeUniqueness(cccd, email, empId);
        validateDepartmentIfPresent(maPhongBan);

        existing.setHoTen(req.getHoTen().trim());
        existing.setCccd(cccd);
        existing.setEmail(email);
        existing.setDienThoai(req.getDienThoai().trim());
        existing.setChucVu(normalizeBlank(req.getChucVu()));
        existing.setMaPhongBan(maPhongBan);
        if (req.getTrangThai() != null && !req.getTrangThai().isBlank()) {
            existing.setTrangThai(validateAllowedStatus(req.getTrangThai(), ALLOWED_EMP_STATUSES, "Trạng thái nhân viên", existing.getTrangThai()));
        }
        nhanVienDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_EMPLOYEE", "nhan_vien:" + empId, SecurityUtils.getClientIp());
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
        List<String> normalizedRoles = normalizeAndValidateRoles(req.getRoles());
        String rawPassword = resolvePasswordOrDefault(req.getMatKhau());

        TaiKhoan tk = new TaiKhoan(
                username,
                passwordEncoder.encode(rawPassword),
                nv.getMaNv(),
                0,
                true,
                TrangThaiTaiKhoan.HOAT_DONG
        );
        taiKhoanDAM.add(tk);
        taiKhoanDAM.replaceRoles(username, normalizedRoles);

        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "CREATE_ACCOUNT_RBAC",
                "tai_khoan:" + username + " (" + nv.getMaNv() + ") -> " + String.join(",", normalizedRoles),
                SecurityUtils.getClientIp()
        );
        return getUserView(username);
    }

    @Transactional
    public QuantriDtos.UserView updateUserRoles(String username, QuantriDtos.UpdateRolesRequest req) {
        String targetUser = requireNonBlank(username, "Tên đăng nhập không được để trống");
        taiKhoanDAM.getById(targetUser)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + targetUser));
        List<String> normalizedRoles = normalizeAndValidateRoles(req.getRoles());

        List<String> currentRoles = taiKhoanDAM.findRolesByUsername(targetUser);
        if (currentRoles.contains(ROLE_ADMIN) && !normalizedRoles.contains(ROLE_ADMIN)) {
            if (targetUser.equals(SecurityUtils.getCurrentUsername())) {
                throw new BusinessException("Không thể tự thu hồi vai trò ROLE_ADMIN của chính mình (BR02)");
            }
            if (taiKhoanDAM.countActiveUsersWithRoleExcluding(ROLE_ADMIN, targetUser) == 0) {
                throw new BusinessException("Không thể thu hồi ROLE_ADMIN của tài khoản quản trị hoạt động cuối cùng (BR02)");
            }
        }

        taiKhoanDAM.replaceRoles(targetUser, normalizedRoles);
        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "UPDATE_USER_ROLES",
                "tai_khoan:" + targetUser + " -> " + String.join(",", normalizedRoles),
                SecurityUtils.getClientIp()
        );
        return getUserView(targetUser);
    }

    @Transactional
    public QuantriDtos.UserView updateUserStatus(String username, QuantriDtos.UpdateStatusRequest req) {
        String targetUser = requireNonBlank(username, "Tên đăng nhập không được để trống");
        taiKhoanDAM.getById(targetUser)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + targetUser));
        TrangThaiTaiKhoan status;
        try {
            status = TrangThaiTaiKhoan.valueOf(req.getTrangThai().trim());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Trạng thái tài khoản không hợp lệ: " + req.getTrangThai());
        }

        if (status != TrangThaiTaiKhoan.HOAT_DONG) {
            if (targetUser.equals(SecurityUtils.getCurrentUsername())) {
                throw new BusinessException("Không thể tự khóa hoặc ngừng hoạt động tài khoản đang đăng nhập");
            }
            List<String> currentRoles = taiKhoanDAM.findRolesByUsername(targetUser);
            if (currentRoles.contains(ROLE_ADMIN)
                    && taiKhoanDAM.countActiveUsersWithRoleExcluding(ROLE_ADMIN, targetUser) == 0) {
                throw new BusinessException("Không thể khóa hoặc ngừng hoạt động tài khoản ROLE_ADMIN cuối cùng (BR02)");
            }
        }

        taiKhoanDAM.updateStatus(targetUser, status);
        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "UPDATE_USER_STATUS",
                "tai_khoan:" + targetUser + " -> " + status.name(),
                SecurityUtils.getClientIp()
        );
        return getUserView(targetUser);
    }

    @Transactional
    public void resetPassword(String username, QuantriDtos.ResetPasswordRequest req) {
        String targetUser = requireNonBlank(username, "Tên đăng nhập không được để trống");
        taiKhoanDAM.getById(targetUser)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + targetUser));
        String tempPwd = resolvePasswordOrDefault(req != null ? req.getMatKhauMoi() : null);
        taiKhoanDAM.updatePassword(targetUser, passwordEncoder.encode(tempPwd), true);
        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "RESET_PASSWORD",
                "tai_khoan:" + targetUser,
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

    private List<String> normalizeAndValidateRoles(List<String> roles) {
        if (roles == null || roles.isEmpty()) {
            throw new BusinessException("Danh sách vai trò không được rỗng");
        }
        Set<String> deduped = new LinkedHashSet<>();
        for (String role : roles) {
            if (role == null || role.isBlank()) {
                throw new BusinessException("Mã vai trò không được để trống");
            }
            String trimmed = role.trim();
            if (vaiTroDAM.getById(trimmed).isEmpty()) {
                throw new ResourceNotFoundException("Vai trò không tồn tại: " + trimmed);
            }
            deduped.add(trimmed);
        }
        return new ArrayList<>(deduped);
    }

    private String resolvePasswordOrDefault(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            return DEFAULT_TEMP_PASSWORD;
        }
        if (rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new BusinessException("Mật khẩu phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự");
        }
        return rawPassword;
    }

    private String validateAllowedStatus(String raw, Set<String> allowed, String label, String fallback) {
        String normalized = normalizeBlank(raw);
        if (normalized == null) {
            return fallback;
        }
        if (!allowed.contains(normalized)) {
            throw new BusinessException(label + " không hợp lệ: " + raw);
        }
        return normalized;
    }

    private String requireNonBlank(String value, String message) {
        String normalized = normalizeBlank(value);
        if (normalized == null) {
            throw new BusinessException(message);
        }
        return normalized;
    }

    private String normalizeBlank(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
