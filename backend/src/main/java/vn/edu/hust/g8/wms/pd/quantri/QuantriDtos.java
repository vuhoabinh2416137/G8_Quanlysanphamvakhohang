package vn.edu.hust.g8.wms.pd.quantri;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import vn.edu.hust.g8.wms.pd.danhmuc.CanhBaoTonKho;

import java.math.BigDecimal;
import java.util.List;

public final class QuantriDtos {

    private QuantriDtos() {
    }

    public static class LoginRequest {
        @NotBlank(message = "Tên đăng nhập không được để trống")
        private String tenDangNhap;
        @NotBlank(message = "Mật khẩu không được để trống")
        private String matKhau;

        public String getTenDangNhap() {
            return tenDangNhap;
        }

        public void setTenDangNhap(String tenDangNhap) {
            this.tenDangNhap = tenDangNhap;
        }

        public String getMatKhau() {
            return matKhau;
        }

        public void setMatKhau(String matKhau) {
            this.matKhau = matKhau;
        }
    }

    public static class LoginResponse {
        private String token;
        private String tenDangNhap;
        private String maNv;
        private String hoTen;
        private String maPhongBan;
        private boolean batBuocDoiMk;
        private List<String> roles;
        private List<String> permissions;

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }

        public String getTenDangNhap() {
            return tenDangNhap;
        }

        public void setTenDangNhap(String tenDangNhap) {
            this.tenDangNhap = tenDangNhap;
        }

        public String getMaNv() {
            return maNv;
        }

        public void setMaNv(String maNv) {
            this.maNv = maNv;
        }

        public String getHoTen() {
            return hoTen;
        }

        public void setHoTen(String hoTen) {
            this.hoTen = hoTen;
        }

        public String getMaPhongBan() {
            return maPhongBan;
        }

        public void setMaPhongBan(String maPhongBan) {
            this.maPhongBan = maPhongBan;
        }

        public boolean isBatBuocDoiMk() {
            return batBuocDoiMk;
        }

        public void setBatBuocDoiMk(boolean batBuocDoiMk) {
            this.batBuocDoiMk = batBuocDoiMk;
        }

        public List<String> getRoles() {
            return roles;
        }

        public void setRoles(List<String> roles) {
            this.roles = roles;
        }

        public List<String> getPermissions() {
            return permissions;
        }

        public void setPermissions(List<String> permissions) {
            this.permissions = permissions;
        }
    }

    public static class ChangePasswordRequest {
        @NotBlank(message = "Mật khẩu cũ không được để trống")
        private String matKhauCu;
        @NotBlank(message = "Mật khẩu mới không được để trống")
        @Size(min = 6, message = "Mật khẩu mới phải có ít nhất 6 ký tự")
        private String matKhauMoi;

        public String getMatKhauCu() {
            return matKhauCu;
        }

        public void setMatKhauCu(String matKhauCu) {
            this.matKhauCu = matKhauCu;
        }

        public String getMatKhauMoi() {
            return matKhauMoi;
        }

        public void setMatKhauMoi(String matKhauMoi) {
            this.matKhauMoi = matKhauMoi;
        }
    }

    public static class DepartmentRequest {
        private String maPhongBan;
        @NotBlank(message = "Tên phòng ban không được để trống")
        private String tenPhongBan;
        private String dienThoai;
        private String diaDiem;
        @DecimalMin(value = "0.0", message = "Hạn mức kỳ phải >= 0")
        private BigDecimal hanMucKy;
        private String trangThai;

        public String getMaPhongBan() {
            return maPhongBan;
        }

        public void setMaPhongBan(String maPhongBan) {
            this.maPhongBan = maPhongBan;
        }

        public String getTenPhongBan() {
            return tenPhongBan;
        }

        public void setTenPhongBan(String tenPhongBan) {
            this.tenPhongBan = tenPhongBan;
        }

        public String getDienThoai() {
            return dienThoai;
        }

        public void setDienThoai(String dienThoai) {
            this.dienThoai = dienThoai;
        }

        public String getDiaDiem() {
            return diaDiem;
        }

        public void setDiaDiem(String diaDiem) {
            this.diaDiem = diaDiem;
        }

        public BigDecimal getHanMucKy() {
            return hanMucKy;
        }

        public void setHanMucKy(BigDecimal hanMucKy) {
            this.hanMucKy = hanMucKy;
        }

        public String getTrangThai() {
            return trangThai;
        }

        public void setTrangThai(String trangThai) {
            this.trangThai = trangThai;
        }
    }

    public static class EmployeeRequest {
        private String maNv;
        @NotBlank(message = "Họ tên không được để trống")
        private String hoTen;
        @NotBlank(message = "CCCD không được để trống")
        private String cccd;
        @NotBlank(message = "Email không được để trống")
        private String email;
        @NotBlank(message = "Số điện thoại không được để trống")
        private String dienThoai;
        private String chucVu;
        private String maPhongBan;
        private String trangThai;

        public String getMaNv() {
            return maNv;
        }

        public void setMaNv(String maNv) {
            this.maNv = maNv;
        }

        public String getHoTen() {
            return hoTen;
        }

        public void setHoTen(String hoTen) {
            this.hoTen = hoTen;
        }

        public String getCccd() {
            return cccd;
        }

        public void setCccd(String cccd) {
            this.cccd = cccd;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getDienThoai() {
            return dienThoai;
        }

        public void setDienThoai(String dienThoai) {
            this.dienThoai = dienThoai;
        }

        public String getChucVu() {
            return chucVu;
        }

        public void setChucVu(String chucVu) {
            this.chucVu = chucVu;
        }

        public String getMaPhongBan() {
            return maPhongBan;
        }

        public void setMaPhongBan(String maPhongBan) {
            this.maPhongBan = maPhongBan;
        }

        public String getTrangThai() {
            return trangThai;
        }

        public void setTrangThai(String trangThai) {
            this.trangThai = trangThai;
        }
    }

    public static class CreateUserRequest {
        @NotBlank(message = "Tên đăng nhập không được để trống")
        private String tenDangNhap;
        private String matKhau;
        @NotBlank(message = "Mã nhân viên không được để trống")
        private String maNv;
        @NotEmpty(message = "Phải gán ít nhất 1 vai trò")
        private List<String> roles;

        public String getTenDangNhap() {
            return tenDangNhap;
        }

        public void setTenDangNhap(String tenDangNhap) {
            this.tenDangNhap = tenDangNhap;
        }

        public String getMatKhau() {
            return matKhau;
        }

        public void setMatKhau(String matKhau) {
            this.matKhau = matKhau;
        }

        public String getMaNv() {
            return maNv;
        }

        public void setMaNv(String maNv) {
            this.maNv = maNv;
        }

        public List<String> getRoles() {
            return roles;
        }

        public void setRoles(List<String> roles) {
            this.roles = roles;
        }
    }

    public static class UpdateRolePermissionsRequest {
        @jakarta.validation.constraints.NotNull(message = "Danh sách quyền không được null")
        private List<String> permissions;

        public List<String> getPermissions() {
            return permissions;
        }

        public void setPermissions(List<String> permissions) {
            this.permissions = permissions;
        }
    }

    public static class UpdateRolesRequest {
        @NotEmpty(message = "Danh sách vai trò không được rỗng")
        private List<String> roles;

        public List<String> getRoles() {
            return roles;
        }

        public void setRoles(List<String> roles) {
            this.roles = roles;
        }
    }

    public static class UpdateStatusRequest {
        @NotBlank(message = "Trạng thái không được để trống")
        private String trangThai;

        public String getTrangThai() {
            return trangThai;
        }

        public void setTrangThai(String trangThai) {
            this.trangThai = trangThai;
        }
    }

    public static class ResetPasswordRequest {
        private String matKhauMoi;

        public String getMatKhauMoi() {
            return matKhauMoi;
        }

        public void setMatKhauMoi(String matKhauMoi) {
            this.matKhauMoi = matKhauMoi;
        }
    }

    public static class UserView {
        private String tenDangNhap;
        private String maNv;
        private String hoTen;
        private String email;
        private String maPhongBan;
        private String tenPhongBan;
        private int soLanSai;
        private boolean batBuocDoiMk;
        private String trangThai;
        private List<String> roles;

        public String getTenDangNhap() {
            return tenDangNhap;
        }

        public void setTenDangNhap(String tenDangNhap) {
            this.tenDangNhap = tenDangNhap;
        }

        public String getMaNv() {
            return maNv;
        }

        public void setMaNv(String maNv) {
            this.maNv = maNv;
        }

        public String getHoTen() {
            return hoTen;
        }

        public void setHoTen(String hoTen) {
            this.hoTen = hoTen;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getMaPhongBan() {
            return maPhongBan;
        }

        public void setMaPhongBan(String maPhongBan) {
            this.maPhongBan = maPhongBan;
        }

        public String getTenPhongBan() {
            return tenPhongBan;
        }

        public void setTenPhongBan(String tenPhongBan) {
            this.tenPhongBan = tenPhongBan;
        }

        public int getSoLanSai() {
            return soLanSai;
        }

        public void setSoLanSai(int soLanSai) {
            this.soLanSai = soLanSai;
        }

        public boolean isBatBuocDoiMk() {
            return batBuocDoiMk;
        }

        public void setBatBuocDoiMk(boolean batBuocDoiMk) {
            this.batBuocDoiMk = batBuocDoiMk;
        }

        public String getTrangThai() {
            return trangThai;
        }

        public void setTrangThai(String trangThai) {
            this.trangThai = trangThai;
        }

        public List<String> getRoles() {
            return roles;
        }

        public void setRoles(List<String> roles) {
            this.roles = roles;
        }
    }

    public static class DashboardSummaryResponse {
        private long tongVatTu;
        private long tongKho;
        private long yeuCauChoDuyet;
        private int soCanhBaoTonThap;
        private List<CanhBaoTonKho> canhBaoTonKho;
        private List<NhatKyKiemToan> hoatDongGanDay;

        public long getTongVatTu() {
            return tongVatTu;
        }

        public void setTongVatTu(long tongVatTu) {
            this.tongVatTu = tongVatTu;
        }

        public long getTongKho() {
            return tongKho;
        }

        public void setTongKho(long tongKho) {
            this.tongKho = tongKho;
        }

        public long getYeuCauChoDuyet() {
            return yeuCauChoDuyet;
        }

        public void setYeuCauChoDuyet(long yeuCauChoDuyet) {
            this.yeuCauChoDuyet = yeuCauChoDuyet;
        }

        public int getSoCanhBaoTonThap() {
            return soCanhBaoTonThap;
        }

        public void setSoCanhBaoTonThap(int soCanhBaoTonThap) {
            this.soCanhBaoTonThap = soCanhBaoTonThap;
        }

        public List<CanhBaoTonKho> getCanhBaoTonKho() {
            return canhBaoTonKho;
        }

        public void setCanhBaoTonKho(List<CanhBaoTonKho> canhBaoTonKho) {
            this.canhBaoTonKho = canhBaoTonKho;
        }

        public List<NhatKyKiemToan> getHoatDongGanDay() {
            return hoatDongGanDay;
        }

        public void setHoatDongGanDay(List<NhatKyKiemToan> hoatDongGanDay) {
            this.hoatDongGanDay = hoatDongGanDay;
        }
    }
}
