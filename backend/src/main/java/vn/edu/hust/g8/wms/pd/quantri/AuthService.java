package vn.edu.hust.g8.wms.pd.quantri;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.g8.wms.dm.dam.NhanVienDAM;
import vn.edu.hust.g8.wms.dm.dam.TaiKhoanDAM;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.foundation.ResourceNotFoundException;
import vn.edu.hust.g8.wms.pa.security.JwtService;
import vn.edu.hust.g8.wms.pa.security.SecurityUtils;
import vn.edu.hust.g8.wms.pa.security.WmsUserPrincipal;
import vn.edu.hust.g8.wms.pd.common.TrangThaiTaiKhoan;

import java.util.List;

@Service
public class AuthService {

    private static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;

    private final TaiKhoanDAM taiKhoanDAM;
    private final NhanVienDAM nhanVienDAM;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogRecorder auditLogRecorder;

    public AuthService(
            TaiKhoanDAM taiKhoanDAM,
            NhanVienDAM nhanVienDAM,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditLogRecorder auditLogRecorder
    ) {
        this.taiKhoanDAM = taiKhoanDAM;
        this.nhanVienDAM = nhanVienDAM;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditLogRecorder = auditLogRecorder;
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public QuantriDtos.LoginResponse login(QuantriDtos.LoginRequest request) {
        String username = request.getTenDangNhap().trim();
        TaiKhoan tk = taiKhoanDAM.getById(username)
                .orElseThrow(() -> {
                    auditLogRecorder.record(null, "LOGIN_FAILED", "unknown_user:" + username, SecurityUtils.getClientIp());
                    return new BusinessException("Tên đăng nhập hoặc mật khẩu không đúng", HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
                });

        if (tk.getTrangThai() != TrangThaiTaiKhoan.HOAT_DONG) {
            auditLogRecorder.record(username, "LOGIN_BLOCKED", "trang_thai:" + tk.getTrangThai(), SecurityUtils.getClientIp());
            throw new BusinessException("Tài khoản đã bị khóa hoặc ngừng hoạt động", HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED");
        }

        if (!passwordEncoder.matches(request.getMatKhau(), tk.getMatKhauHash())) {
            int newFailCount = tk.getSoLanSai() + 1;
            TrangThaiTaiKhoan nextStatus = newFailCount >= MAX_FAILED_LOGIN_ATTEMPTS
                    ? TrangThaiTaiKhoan.BI_KHOA
                    : TrangThaiTaiKhoan.HOAT_DONG;
            taiKhoanDAM.updateLoginFailure(username, newFailCount, nextStatus);
            auditLogRecorder.record(
                    username,
                    nextStatus == TrangThaiTaiKhoan.BI_KHOA ? "ACCOUNT_LOCKED_BR03" : "LOGIN_FAILED",
                    "so_lan_sai=" + newFailCount,
                    SecurityUtils.getClientIp()
            );
            if (nextStatus == TrangThaiTaiKhoan.BI_KHOA) {
                throw new BusinessException(
                        "Tài khoản đã bị khóa do nhập sai mật khẩu 5 lần liên tiếp (BR03)",
                        HttpStatus.UNAUTHORIZED,
                        "INVALID_CREDENTIALS"
                );
            }
            throw new BusinessException("Tên đăng nhập hoặc mật khẩu không đúng", HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
        }

        taiKhoanDAM.resetLoginSuccess(username);

        NhanVien nv = nhanVienDAM.getById(tk.getMaNv())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ nhân viên của tài khoản " + username));
        List<String> roles = taiKhoanDAM.findRolesByUsername(username);
        List<String> permissions = taiKhoanDAM.findPermissionsByUsername(username);

        WmsUserPrincipal principal = new WmsUserPrincipal(
                tk.getTenDangNhap(),
                "",
                nv.getMaNv(),
                nv.getHoTen(),
                nv.getMaPhongBan(),
                tk.isBatBuocDoiMk(),
                true,
                true,
                roles,
                permissions
        );
        String token = jwtService.generateToken(principal);

        auditLogRecorder.record(username, "LOGIN_SUCCESS", "tai_khoan:" + username, SecurityUtils.getClientIp());

        return buildLoginResponse(token, principal);
    }

    @Transactional(readOnly = true)
    public QuantriDtos.LoginResponse me() {
        String username = SecurityUtils.getCurrentUsername();
        TaiKhoan tk = taiKhoanDAM.getById(username)
                .orElseThrow(() -> new BusinessException("Phiên đăng nhập không hợp lệ", HttpStatus.UNAUTHORIZED));
        NhanVien nv = nhanVienDAM.getById(tk.getMaNv())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ nhân viên"));
        List<String> roles = taiKhoanDAM.findRolesByUsername(username);
        List<String> permissions = taiKhoanDAM.findPermissionsByUsername(username);

        QuantriDtos.LoginResponse resp = new QuantriDtos.LoginResponse();
        resp.setTenDangNhap(tk.getTenDangNhap());
        resp.setMaNv(nv.getMaNv());
        resp.setHoTen(nv.getHoTen());
        resp.setMaPhongBan(nv.getMaPhongBan());
        resp.setBatBuocDoiMk(tk.isBatBuocDoiMk());
        resp.setRoles(roles);
        resp.setPermissions(permissions);
        return resp;
    }

    @Transactional
    public void changePassword(QuantriDtos.ChangePasswordRequest request) {
        String username = SecurityUtils.getCurrentUsername();
        TaiKhoan tk = taiKhoanDAM.getById(username)
                .orElseThrow(() -> new BusinessException("Chưa xác thực người dùng", HttpStatus.UNAUTHORIZED));

        if (!passwordEncoder.matches(request.getMatKhauCu(), tk.getMatKhauHash())) {
            throw new BusinessException("Mật khẩu cũ không chính xác", HttpStatus.UNPROCESSABLE_ENTITY, "WRONG_OLD_PASSWORD");
        }
        if (request.getMatKhauCu().equals(request.getMatKhauMoi())) {
            throw new BusinessException("Mật khẩu mới phải khác mật khẩu hiện tại", HttpStatus.UNPROCESSABLE_ENTITY);
        }

        String newHash = passwordEncoder.encode(request.getMatKhauMoi());
        taiKhoanDAM.updatePassword(username, newHash, false);
        auditLogRecorder.record(username, "CHANGE_PASSWORD", "tai_khoan:" + username + " (BR40)", SecurityUtils.getClientIp());
    }

    private QuantriDtos.LoginResponse buildLoginResponse(String token, WmsUserPrincipal principal) {
        QuantriDtos.LoginResponse resp = new QuantriDtos.LoginResponse();
        resp.setToken(token);
        resp.setTenDangNhap(principal.getTenDangNhap());
        resp.setMaNv(principal.getMaNv());
        resp.setHoTen(principal.getHoTen());
        resp.setMaPhongBan(principal.getMaPhongBan());
        resp.setBatBuocDoiMk(principal.isBatBuocDoiMk());
        resp.setRoles(principal.getRoles());
        resp.setPermissions(principal.getPermissions());
        return resp;
    }
}
