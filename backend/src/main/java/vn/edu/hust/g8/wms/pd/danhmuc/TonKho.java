package vn.edu.hust.g8.wms.pd.danhmuc;

import java.time.LocalDateTime;

public class TonKho {
    private String maKho;
    private String tenKho;
    private String maVt;
    private String tenVt;
    private String donViTinh;
    private int soLuongThucTe;
    private int soLuongDaGiuCho;
    private int nguongToiThieu;
    private int nguongToiDa;
    private boolean dangKhoaKiemKe;
    private LocalDateTime ngayCapNhat;

    public TonKho() {
    }

    public TonKho(String maKho, String maVt, int soLuongThucTe, int soLuongDaGiuCho, int nguongToiThieu, int nguongToiDa, boolean dangKhoaKiemKe, LocalDateTime ngayCapNhat) {
        this.maKho = maKho;
        this.maVt = maVt;
        this.soLuongThucTe = soLuongThucTe;
        this.soLuongDaGiuCho = soLuongDaGiuCho;
        this.nguongToiThieu = nguongToiThieu;
        this.nguongToiDa = nguongToiDa;
        this.dangKhoaKiemKe = dangKhoaKiemKe;
        this.ngayCapNhat = ngayCapNhat;
    }

    public int getSoLuongKhaDung() {
        return Math.max(0, soLuongThucTe - soLuongDaGiuCho);
    }

    public boolean isLowStock() {
        return soLuongThucTe <= nguongToiThieu;
    }

    public String getMaKho() {
        return maKho;
    }

    public void setMaKho(String maKho) {
        this.maKho = maKho;
    }

    public String getTenKho() {
        return tenKho;
    }

    public void setTenKho(String tenKho) {
        this.tenKho = tenKho;
    }

    public String getMaVt() {
        return maVt;
    }

    public void setMaVt(String maVt) {
        this.maVt = maVt;
    }

    public String getTenVt() {
        return tenVt;
    }

    public void setTenVt(String tenVt) {
        this.tenVt = tenVt;
    }

    public String getDonViTinh() {
        return donViTinh;
    }

    public void setDonViTinh(String donViTinh) {
        this.donViTinh = donViTinh;
    }

    public int getSoLuongThucTe() {
        return soLuongThucTe;
    }

    public void setSoLuongThucTe(int soLuongThucTe) {
        this.soLuongThucTe = soLuongThucTe;
    }

    public int getSoLuongDaGiuCho() {
        return soLuongDaGiuCho;
    }

    public void setSoLuongDaGiuCho(int soLuongDaGiuCho) {
        this.soLuongDaGiuCho = soLuongDaGiuCho;
    }

    public int getNguongToiThieu() {
        return nguongToiThieu;
    }

    public void setNguongToiThieu(int nguongToiThieu) {
        this.nguongToiThieu = nguongToiThieu;
    }

    public int getNguongToiDa() {
        return nguongToiDa;
    }

    public void setNguongToiDa(int nguongToiDa) {
        this.nguongToiDa = nguongToiDa;
    }

    public boolean isDangKhoaKiemKe() {
        return dangKhoaKiemKe;
    }

    public void setDangKhoaKiemKe(boolean dangKhoaKiemKe) {
        this.dangKhoaKiemKe = dangKhoaKiemKe;
    }

    public LocalDateTime getNgayCapNhat() {
        return ngayCapNhat;
    }

    public void setNgayCapNhat(LocalDateTime ngayCapNhat) {
        this.ngayCapNhat = ngayCapNhat;
    }
}
