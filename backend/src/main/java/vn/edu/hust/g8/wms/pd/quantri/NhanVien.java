package vn.edu.hust.g8.wms.pd.quantri;

public class NhanVien {
    private String maNv;
    private String hoTen;
    private String cccd;
    private String email;
    private String dienThoai;
    private String chucVu;
    private String maPhongBan;
    private String trangThai;

    public NhanVien() {
    }

    public NhanVien(String maNv, String hoTen, String cccd, String email, String dienThoai, String chucVu, String maPhongBan, String trangThai) {
        this.maNv = maNv;
        this.hoTen = hoTen;
        this.cccd = cccd;
        this.email = email;
        this.dienThoai = dienThoai;
        this.chucVu = chucVu;
        this.maPhongBan = maPhongBan;
        this.trangThai = trangThai;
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
