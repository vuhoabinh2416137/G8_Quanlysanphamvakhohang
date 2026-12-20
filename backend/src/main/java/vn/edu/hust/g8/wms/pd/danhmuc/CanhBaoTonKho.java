package vn.edu.hust.g8.wms.pd.danhmuc;

import java.time.LocalDateTime;

public class CanhBaoTonKho {
    private String maKho;
    private String tenKho;
    private String maVt;
    private String tenVt;
    private String donViTinh;
    private int soLuongThucTe;
    private int soLuongDaGiuCho;
    private int soLuongKhaDung;
    private int nguongToiThieu;
    private int nguongToiDa;
    private LocalDateTime ngayCapNhat;

    public CanhBaoTonKho() {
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

    public int getSoLuongKhaDung() {
        return soLuongKhaDung;
    }

    public void setSoLuongKhaDung(int soLuongKhaDung) {
        this.soLuongKhaDung = soLuongKhaDung;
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

    public LocalDateTime getNgayCapNhat() {
        return ngayCapNhat;
    }

    public void setNgayCapNhat(LocalDateTime ngayCapNhat) {
        this.ngayCapNhat = ngayCapNhat;
    }
}
